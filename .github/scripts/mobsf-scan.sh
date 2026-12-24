#!/usr/bin/env bash
# Análise estática de segurança com MobSF (MASVS, FTR-40).
#
# Envia o APK a um MobSF já em execução, salva o relatório JSON e aplica o gate de severidade alta.
#
# Uso:    mobsf-scan.sh <apk> [diretório-de-saída]
# Env:    MOBSF_API_KEY       (obrigatória) chave da API do MobSF
#         MOBSF_URL           (padrão http://localhost:8000)
#         MOBSF_MAX_HIGH      máximo de achados `high` permitidos (vazio = só informa, nunca reprova)
#         MOBSF_IGNORE_TITLES títulos de achados ignorados no gate, um por linha. Padrão: o achado de
#                             "certificado de assinatura ausente" (builds de PR não são assinados; o
#                             release.yml assina).
# Saída:  <dir>/mobsf-report.json e <dir>/summary.md (também anexado ao job summary do GitHub Actions).
set -euo pipefail

APK="${1:?informe o caminho do APK}"
OUT="${2:-mobsf-out}"
URL="${MOBSF_URL:-http://localhost:8000}"
KEY="${MOBSF_API_KEY:?defina MOBSF_API_KEY}"
MAX_HIGH="${MOBSF_MAX_HIGH:-}"
IGNORE_TITLES="${MOBSF_IGNORE_TITLES-Missing Code Signing certificate}"

mkdir -p "$OUT"

echo "Aguardando o MobSF em $URL ..."
for _ in $(seq 1 60); do
  if curl -s -o /dev/null "$URL/"; then ready=1; break; fi
  sleep 5
done
[ "${ready:-0}" = 1 ] || { echo "MobSF não respondeu a tempo." >&2; exit 1; }

echo "Enviando $(basename "$APK") ..."
upload="$(curl -sf -H "Authorization: $KEY" -F "file=@$APK" "$URL/api/v1/upload")"
hash="$(jq -er '.hash' <<<"$upload")"
file_name="$(jq -er '.file_name' <<<"$upload")"
scan_type="$(jq -er '.scan_type' <<<"$upload")"

echo "Analisando (hash $hash) ..."
curl -sf --max-time 1200 -H "Authorization: $KEY" \
  --data-urlencode "hash=$hash" --data-urlencode "scan_type=$scan_type" --data-urlencode "file_name=$file_name" \
  "$URL/api/v1/scan" -o "$OUT/scan-response.json"
curl -sf --max-time 300 -H "Authorization: $KEY" --data-urlencode "hash=$hash" \
  "$URL/api/v1/report_json" -o "$OUT/mobsf-report.json"
rm -f "$OUT/scan-response.json"

report="$OUT/mobsf-report.json"
ignore_json="$(printf '%s' "$IGNORE_TITLES" | jq -Rs 'split("\n") | map(select(length > 0))')"

# Achados de severidade alta que contam para o gate (os ignorados aparecem à parte no resumo).
counted="$(jq --argjson ignore "$ignore_json" '[.appsec.high[]? | select(.title as $t | $ignore | index($t) | not)]' "$report")"
ignored="$(jq --argjson ignore "$ignore_json" '[.appsec.high[]? | select(.title as $t | $ignore | index($t))]' "$report")"
high_count="$(jq 'length' <<<"$counted")"

{
  echo "## Análise estática MobSF"
  echo
  jq -r '"- App: `\(.package_name)` \(.version_name) (MobSF \(.version // "?"))\n- Pontuação de segurança: **\(.appsec.security_score)/100**\n- Alta: **\(.appsec.high | length)** · Aviso: **\(.appsec.warning | length)** · Info: \(.appsec.info | length) · Seguro: \(.appsec.secure | length)"' "$report"
  echo
  if [ "$(jq 'length' <<<"$counted")" -gt 0 ]; then
    echo "### Severidade alta (contam para o gate)"
    jq -r '.[] | "- \(.title) (`\(.section)`)"' <<<"$counted"
    echo
  fi
  if [ "$(jq 'length' <<<"$ignored")" -gt 0 ]; then
    echo "### Severidade alta ignorada (ver \"Achados aceitos\" em docs/security/MASVS.md)"
    jq -r '.[] | "- \(.title) (`\(.section)`)"' <<<"$ignored"
    echo
  fi
  echo "### Avisos"
  jq -r '.appsec.warning[]? | "- \(.title) (`\(.section)`)"' "$report"
  echo
  if [ -z "$MAX_HIGH" ]; then
    echo "> Gate desativado (\`MOBSF_MAX_HIGH\` não definida): somente informativo."
  else
    echo "> Gate: máximo de $MAX_HIGH achado(s) de severidade alta; encontrados: $high_count."
  fi
} | tee "$OUT/summary.md"

if [ -n "${GITHUB_STEP_SUMMARY:-}" ]; then
  cat "$OUT/summary.md" >>"$GITHUB_STEP_SUMMARY"
fi

if [ -n "$MAX_HIGH" ] && [ "$high_count" -gt "$MAX_HIGH" ]; then
  echo "Reprovado: $high_count achado(s) de severidade alta (máximo permitido: $MAX_HIGH)." >&2
  exit 1
fi
