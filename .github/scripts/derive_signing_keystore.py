#!/usr/bin/env python3
"""
Deterministically derives a 2048-bit RSA private key and self-signed X.509 v3 certificate
from KORE_SIGNING_SECRET (via PBKDF2-HMAC-SHA256) and packages them into a PKCS12 keystore
with alias 'upload' so every GitHub Actions build signs APKs with the exact same certificate
without storing any keystore file in git or requiring local keytool commands.
"""

import base64
import hashlib
import os
import subprocess
import sys
import tempfile

SMALL_PRIMES = (
    3, 5, 7, 11, 13, 17, 19, 23, 29, 31, 37, 41, 43, 47, 53,
    59, 61, 67, 71, 73, 79, 83, 89, 97, 101, 103, 107, 109, 113, 127, 131,
)
MR_BASES = (
    2, 3, 5, 7, 11, 13, 17, 19, 23, 29, 31, 37, 41, 43, 47, 53,
    59, 61, 67, 71, 73, 79, 83, 89, 97, 101, 103, 107, 109, 113, 127, 131,
)


def asn1_len(length: int) -> bytes:
    if length < 0x80:
        return bytes([length])
    encoded = length.to_bytes((length.bit_length() + 7) // 8, "big")
    return bytes([0x80 | len(encoded)]) + encoded


def der_tlv(tag: int, body: bytes) -> bytes:
    return bytes([tag]) + asn1_len(len(body)) + body


def der_int(value: int) -> bytes:
    if value == 0:
        raw = b"\x00"
    else:
        raw = value.to_bytes((value.bit_length() + 7) // 8, "big")
        if raw[0] & 0x80:
            raw = b"\x00" + raw
    return der_tlv(0x02, raw)


def der_seq(*items: bytes) -> bytes:
    return der_tlv(0x30, b"".join(items))


def der_set(*items: bytes) -> bytes:
    return der_tlv(0x31, b"".join(items))


def der_oid(oid_bytes: bytes) -> bytes:
    return der_tlv(0x06, oid_bytes)


def der_null() -> bytes:
    return b"\x05\x00"


def der_utf8(text: str) -> bytes:
    return der_tlv(0x0C, text.encode("utf-8"))


def der_printable(text: str) -> bytes:
    return der_tlv(0x13, text.encode("ascii"))


def der_utctime(text: str) -> bytes:
    return der_tlv(0x17, text.encode("ascii"))


def der_gentime(text: str) -> bytes:
    return der_tlv(0x18, text.encode("ascii"))


def der_bitstr(payload: bytes) -> bytes:
    return der_tlv(0x03, b"\x00" + payload)


def is_probable_prime(candidate: int) -> bool:
    for prime in SMALL_PRIMES:
        if candidate % prime == 0:
            return False
    d = candidate - 1
    r = 0
    while (d & 1) == 0:
        d >>= 1
        r += 1
    for base in MR_BASES:
        x = pow(base, d, candidate)
        if x == 1 or x == candidate - 1:
            continue
        for _ in range(r - 1):
            x = pow(x, 2, candidate)
            if x == candidate - 1:
                break
        else:
            return False
    return True


def derive_prime(master_seed: bytes, label: bytes) -> int:
    counter = 0
    while True:
        blocks = []
        for sub in range(4):
            salt = label + counter.to_bytes(4, "big") + sub.to_bytes(1, "big")
            blocks.append(hashlib.pbkdf2_hmac("sha256", master_seed, salt, 1, dklen=32))
        raw = bytearray(b"".join(blocks))
        raw[0] |= 0xC0  # Keep top two bits set so p * q is strictly 2048 bits
        raw[-1] |= 0x01
        base_candidate = int.from_bytes(raw, "big")
        for offset in range(0, 4000, 2):
            candidate = base_candidate + offset
            if (
                candidate.bit_length() == 1024
                and (candidate - 1) % 65537 != 0
                and is_probable_prime(candidate)
            ):
                return candidate
        counter += 1


def main() -> int:
    if len(sys.argv) != 2:
        print("Usage: derive_signing_keystore.py <output_keystore_path>", file=sys.stderr)
        return 2

    out_keystore_path = sys.argv[1]
    secret = os.environ.get("KORE_SIGNING_SECRET", "").strip()
    store_password = os.environ.get("DERIVED_STORE_PASSWORD", "").strip()
    if not secret or not store_password:
        print("Missing KORE_SIGNING_SECRET or DERIVED_STORE_PASSWORD environment variable.", file=sys.stderr)
        return 1

    master_seed = hashlib.pbkdf2_hmac(
        "sha256",
        secret.encode("utf-8"),
        b"KoreDS-APK-Signing-Key-v1",
        600_000,
        dklen=64,
    )
    p = derive_prime(master_seed, b"prime-p")
    q = derive_prime(master_seed, b"prime-q")
    if p == q:
        q = derive_prime(master_seed, b"prime-q-alt")
    if p < q:
        p, q = q, p

    n = p * q
    e = 65537
    phi = (p - 1) * (q - 1)
    d = pow(e, -1, phi)
    dmp1 = d % (p - 1)
    dmq1 = d % (q - 1)
    iqmp = pow(q, -1, p)

    pkcs1_priv = der_seq(
        der_int(0),
        der_int(n),
        der_int(e),
        der_int(d),
        der_int(p),
        der_int(q),
        der_int(dmp1),
        der_int(dmq1),
        der_int(iqmp),
    )

    rsa_oid = bytes.fromhex("2a864886f70d010101")
    sha256_rsa_oid = bytes.fromhex("2a864886f70d01010b")
    alg_rsa = der_seq(der_oid(rsa_oid), der_null())
    alg_sha256_rsa = der_seq(der_oid(sha256_rsa_oid), der_null())

    spki = der_seq(alg_rsa, der_bitstr(der_seq(der_int(n), der_int(e))))
    distinguished_name = der_seq(
        der_set(der_seq(der_oid(bytes.fromhex("550406")), der_printable("US"))),
        der_set(der_seq(der_oid(bytes.fromhex("55040a")), der_utf8("KoreDS"))),
        der_set(der_seq(der_oid(bytes.fromhex("550403")), der_utf8("KoreDS Release"))),
    )
    serial_bytes = hashlib.sha256(b"serial:" + n.to_bytes(256, "big")).digest()[:16]
    serial_int = (int.from_bytes(serial_bytes, "big") & ((1 << 127) - 1)) | 1
    validity = der_seq(der_utctime("250101000000Z"), der_gentime("20550101000000Z"))
    v3_version = der_tlv(0xA0, der_int(2))
    tbs_cert = der_seq(
        v3_version,
        der_int(serial_int),
        alg_sha256_rsa,
        distinguished_name,
        validity,
        distinguished_name,
        spki,
    )

    # Deterministic PKCS#1 v1.5 SHA-256 signature over fixed TBSCertificate
    digest_info_prefix = bytes.fromhex("3031300d060960864801650304020105000420")
    digest_info = digest_info_prefix + hashlib.sha256(tbs_cert).digest()
    padding_len = 256 - 3 - len(digest_info)
    padded_msg = b"\x00\x01" + (b"\xff" * padding_len) + b"\x00" + digest_info
    sig_bytes = pow(int.from_bytes(padded_msg, "big"), d, n).to_bytes(256, "big")

    cert_der = der_seq(tbs_cert, alg_sha256_rsa, der_bitstr(sig_bytes))
    cert_sha256 = hashlib.sha256(cert_der).digest()
    short_key_id = ":".join(f"{b:02X}" for b in cert_sha256[:4])

    with tempfile.TemporaryDirectory() as tmp_dir:
        key_pem = os.path.join(tmp_dir, "key.pem")
        cert_pem = os.path.join(tmp_dir, "cert.pem")
        with open(key_pem, "wb") as key_file:
            key_file.write(
                b"-----BEGIN RSA PRIVATE KEY-----\n"
                + base64.encodebytes(pkcs1_priv)
                + b"-----END RSA PRIVATE KEY-----\n"
            )
        with open(cert_pem, "wb") as cert_file:
            cert_file.write(
                b"-----BEGIN CERTIFICATE-----\n"
                + base64.encodebytes(cert_der)
                + b"-----END CERTIFICATE-----\n"
            )
        subprocess.run(
            [
                "openssl",
                "pkcs12",
                "-export",
                "-inkey",
                key_pem,
                "-in",
                cert_pem,
                "-name",
                "upload",
                "-out",
                out_keystore_path,
                "-passout",
                f"pass:{store_password}",
            ],
            check=True,
            stdout=subprocess.DEVNULL,
            stderr=subprocess.PIPE,
        )

    print(short_key_id)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
