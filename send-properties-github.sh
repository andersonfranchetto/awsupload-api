REPO="andersonfranchetto/mydocs-awsupload-api"
ENV="homol"
INPUT_FILE="src/main/resources/application-homol.properties"

# Pipeline de Limpeza (Remove comentários e linhas vazias)
cat "$INPUT_FILE" | \
sed '/^[[:space:]]*#/d; /^[[:space:]]*$/d' | \
grep '=' | \
while IFS='=' read -r key value; do

    key_clean=$(echo "$key" | xargs)
    GITHUB_NAME=$(echo "$key_clean" | tr '.-' '_')
    value_clean=$(echo "$value" | xargs)
    NAME_UPPER=$(echo "$GITHUB_NAME" | tr '[:lower:]' '[:upper:]')

    if [[ ! -z "$GITHUB_NAME" && ! -z "$value_clean" ]]; then

        # CONDIÇÃO: Verifica se contém 'KEY', 'SECRET' ou 'PASSWORD'
        if echo "$NAME_UPPER" | grep -qE "(KEY|SECRET|PASSWORD)"; then

            # --- ENVIA COMO SECRET ---
            echo "✅ Definindo SECRET: $GITHUB_NAME no ambiente: $ENV"
            echo "$value_clean" | gh secret set "$GITHUB_NAME" --repo "$REPO" --env "$ENV"

        else

            # --- ENVIA COMO VARIÁVEL COMUM ---
            echo "➡️ Definindo VAR: $GITHUB_NAME no ambiente: $ENV"
            gh variable set "$GITHUB_NAME" --body "$value_clean" --repo "$REPO" --env "$ENV"

        fi
    fi
done