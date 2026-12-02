# Andromining persistent APK signing

Generate and retain a private signing key on your own trusted computer. Do not commit the key, passwords or base64 key data. Back up the key securely; losing it prevents future upgrades.

Using authenticated GitHub CLI (repository administrator) from a trusted Linux/macOS/WSL terminal:

```bash
umask 077
keytool -genkeypair -keystore andromining-release.p12 -storetype PKCS12 -alias andromining -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=Andromining"
base64 < andromining-release.p12 | tr -d '\n' | gh secret set ANDROMINING_KEYSTORE_B64 --repo MonaziteC/Andromining
gh secret set ANDROMINING_STORE_PASSWORD --repo MonaziteC/Andromining
gh secret set ANDROMINING_KEY_PASSWORD --repo MonaziteC/Andromining
gh variable set ANDROMINING_KEY_ALIAS --body andromining --repo MonaziteC/Andromining
keytool -list -v -keystore andromining-release.p12 -alias andromining
# Copy the SHA256 certificate fingerprint from keytool (not the APK file checksum).
gh variable set ANDROMINING_CERT_SHA256 --repo MonaziteC/Andromining --body 'PASTE_SHA256_CERTIFICATE_FINGERPRINT'
gh workflow run build-app.yml --repo MonaziteC/Andromining --ref main
```

PKCS12 uses the same store and key password. Enter the same password for both GitHub secrets. Never transmit it in chat or commit it. The CI build validates the certificate before uploading; any partial configuration fails. Without any signing configuration, the preview APK is debug-signed and the artifact includes a clear warning. Existing debug-signed installs generally need a final uninstall/reinstall to migrate; preserve original AMP files and record settings before uninstalling. This configuration does not recover earlier temporary keys.
