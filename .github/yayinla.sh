#!/usr/bin/env bash
# Derlenen APK'yı GitHub Releases'a koyar. Sabit indirme bağlantısı:
# https://github.com/<sahip>/<repo>/releases/latest/download/deleter.apk
#  - Etiketli derleme (ör. v1.0.0): gerçek sürüm, ön sürüm değil, "latest". Kalıcı imza şart.
#  - Dal derlemesi: henüz gerçek sürüm yoksa "latest" olur (deneme için aynı bağlantı);
#    gerçek sürüm çıktıktan sonra ön sürüm olarak yayınlanır, bağlantı gerçek sürümde kalır.
set -euo pipefail

APK=$(ls app/build/outputs/apk/release/*.apk | head -n 1)
case "$APK" in
  *unsigned*) echo "İmzasız APK yayınlanmaz."; exit 1 ;;
esac
cp "$APK" "$RUNNER_TEMP/deleter.apk"

if [ "${GITHUB_REF_TYPE:-}" = "tag" ]; then
  if [ "${IMZA_TURU:-}" != "kalici" ]; then
    echo "::error::Gerçek sürüm yalnızca kalıcı imzayla yayınlanır."
    exit 1
  fi
  SURUM="${GITHUB_REF_NAME#v}"
  gh release create "$GITHUB_REF_NAME" "$RUNNER_TEMP/deleter.apk" \
    --verify-tag \
    --title "Deleter ${SURUM}" \
    --notes-file docs/SURUM-NOTLARI.md \
    --latest
  exit 0
fi

ETIKET="apk-${GITHUB_RUN_NUMBER}"
SURUM="0.1.${GITHUB_RUN_NUMBER}"
NOT="Deleter ${SURUM} · dal: ${GITHUB_REF_NAME} · işlem: ${GITHUB_SHA:0:7}"
if [ "${IMZA_TURU:-}" = "gecici" ]; then
  NOT="${NOT}

Geçici imza: KEYSTORE_PAROLA secret'ı eklenmemiş. Kalıcı imzalı sürüme geçerken bu uygulamayı bir kez kaldırıp yeniden kurman gerekir."
fi

# Gerçek (v ile başlayan, ön sürüm olmayan) bir sürüm var mı?
GERCEK=$(gh release list --limit 100 --json tagName,isPrerelease \
  --jq '[.[] | select((.tagName | startswith("v")) and (.isPrerelease | not))] | length')

# V2 ve sonrası geliştirme dalları sabit bağlantıyı değiştirmez: ön sürüm, kendi bağlantısıyla.
GELISTIRME=0
case "${GITHUB_REF_NAME}" in
  claude/v2*|claude/v3*|claude/v4*) GELISTIRME=1 ;;
esac

if [ "$GERCEK" -gt 0 ] || [ "$GELISTIRME" -eq 1 ]; then
  gh release create "$ETIKET" "$RUNNER_TEMP/deleter.apk" \
    --target "$GITHUB_SHA" \
    --title "Deleter ${SURUM} (geliştirme)" \
    --notes "$NOT" \
    --prerelease \
    --latest=false
else
  gh release create "$ETIKET" "$RUNNER_TEMP/deleter.apk" \
    --target "$GITHUB_SHA" \
    --title "Deleter ${SURUM}" \
    --notes "$NOT" \
    --latest
fi
