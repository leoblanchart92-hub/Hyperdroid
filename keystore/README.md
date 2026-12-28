# Hyperdroid release signing keystore

This directory contains `hyperdroid-release.p12`, a PKCS#12 signing keystore used
by the GitHub Actions release workflow to produce **reproducibly signed** APKs.

Why it is here: the repository's CI token cannot write GitHub Actions secrets,
and a reproducible signature is required so that the in-app automatic updater can
install newer APKs over an existing install (Android refuses to update an app
whose signature changed).

Security note: this is a self-signed demo key. For a production release you
should replace it with a private keystore stored in GitHub Actions secrets and
remove this file from the repository. Treat `keystore/` as public once committed.

- Alias:       `hyperdroid`
- Store type:  PKCS12
- Passwords:   see `gradle.properties` (`HYPERDROID_*` keys)

Regenerate (requires openssl + Java keytool if you want JKS instead):
```
openssl req -x509 -newkey rsa:2048 -keyout key.pem -out cert.pem -days 10000 \
  -nodes -subj "/C=US/O=Hyperdroid/CN=Hyperdroid Release"
openssl pkcs12 -export -inkey key.pem -in cert.pem -out hyperdroid-release.p12 \
  -name hyperdroid -passout pass:hyperdroid
```
