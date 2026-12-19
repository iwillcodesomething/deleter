#!/usr/bin/env bash
# APK imza anahtarını hazırlar. Anahtar repoda düz hâlde DURMAZ.
#  - KEYSTORE_PAROLA secret'ı varsa: imza/deleter.keystore.enc o parolayla açılır.
#    Dosya henüz yoksa bir kez üretilir, parolayla şifrelenip dala eklenir (kalıcı imza).
#  - Secret yoksa: yalnızca bu derleme için geçici bir anahtar üretilir (geçici imza).
#    Geçici imzalı APK'dan kalıcıya geçerken uygulamayı bir kez kaldırıp kurmak gerekir.
set -euo pipefail

SIFRELI="imza/deleter.keystore.enc"
ANAHTAR="$RUNNER_TEMP/deleter.keystore"

if [ -n "${KEYSTORE_PAROLA:-}" ]; then
  if [ ! -f "$SIFRELI" ] && [ "${GITHUB_REF_TYPE:-}" = "tag" ]; then
    echo "::error::Etiketli sürüm için kalıcı anahtar dalda olmalı. Önce bir dal derlemesi anahtarı üretsin."
    exit 1
  fi
  if [ -f "$SIFRELI" ]; then
    openssl enc -d -aes-256-cbc -pbkdf2 -iter 200000 -in "$SIFRELI" -out "$ANAHTAR" -pass env:KEYSTORE_PAROLA
  else
    keytool -genkeypair -keystore "$ANAHTAR" -storetype PKCS12 -alias deleter \
      -keyalg RSA -keysize 4096 -validity 36500 \
      -storepass "$KEYSTORE_PAROLA" -keypass "$KEYSTORE_PAROLA" -dname "CN=Deleter, O=iwillcodesomething"
    mkdir -p imza
    openssl enc -aes-256-cbc -pbkdf2 -iter 200000 -salt -in "$ANAHTAR" -out "$SIFRELI" -pass env:KEYSTORE_PAROLA
    git config user.name "github-actions[bot]"
    git config user.email "41898282+github-actions[bot]@users.noreply.github.com"
    git add "$SIFRELI"
    git commit -m "İmza anahtarı eklendi (KEYSTORE_PAROLA ile şifreli)"
    git push origin "HEAD:${GITHUB_REF_NAME}"
  fi
  echo "tur=kalici" >> "$GITHUB_OUTPUT"
else
  if [ "${GITHUB_REF_TYPE:-}" = "tag" ]; then
    echo "::error::Etiketli (gerçek) sürüm geçici anahtarla imzalanmaz: KEYSTORE_PAROLA secret'ı gerekli."
    exit 1
  fi
  GECICI="gecici-$(openssl rand -hex 16)"
  keytool -genkeypair -keystore "$ANAHTAR" -storetype PKCS12 -alias deleter \
    -keyalg RSA -keysize 2048 -validity 3650 \
    -storepass "$GECICI" -keypass "$GECICI" -dname "CN=Deleter gecici"
  echo "::add-mask::$GECICI"
  echo "DELETER_KEYSTORE_PAROLA=$GECICI" >> "$GITHUB_ENV"
  echo "tur=gecici" >> "$GITHUB_OUTPUT"
  echo "::warning::KEYSTORE_PAROLA secret'ı yok; APK geçici anahtarla imzalandı."
fi

echo "DELETER_KEYSTORE=$ANAHTAR" >> "$GITHUB_ENV"
