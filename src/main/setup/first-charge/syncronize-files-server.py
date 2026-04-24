import os
import sys
import sqlite3
import requests
import argparse
import concurrent.futures
import mimetypes
import time

# --- AUXILIARES ---
def init_db(db_path):
    conn = sqlite3.connect(db_path, timeout=30, check_same_thread=False)
    conn.execute('CREATE TABLE IF NOT EXISTS arquivos (path TEXT PRIMARY KEY, status TEXT, retry_count INTEGER DEFAULT 0)')
    conn.commit()
    return conn

def obter_dados_upload(caminho_completo, args):
    """Busca dados de upload (Simples ou Multipart) na API"""
    nome_arquivo = os.path.basename(caminho_completo)
    _, extensao = os.path.splitext(nome_arquivo)
    tamanho = os.path.getsize(caminho_completo)
    content_type, _ = mimetypes.guess_type(caminho_completo)
    content_type = content_type or "application/octet-stream"
    webkit_path = os.path.relpath(caminho_completo, args.dir).replace("\\", "/")

    headers = {
        "Authorization": f"Bearer {args.token}",
        "Content-Type": "application/json"
    }

    payload = [{
        "fileMetadata": {
            "name": nome_arquivo,
            "extension": extensao,
            "size": tamanho,
            "contentType": content_type
        },
        "webKitRelativePath": webkit_path,
        "directory": { "id": args.dir_id, "path": args.dir_path }
    }]

    try:
        response = requests.post(args.api_url, json=payload, headers=headers, timeout=20)
        if response.status_code in [200, 201]:
            data = response.json()
            if "uploadUrls" in data and len(data["uploadUrls"]) > 0:
                return data["uploadUrls"][0], content_type
    except Exception as e:
        print(f"[FALHA API] {nome_arquivo}: {e}")
    return None, None

def upload_multipart(dados, caminho_completo, content_type, args):
    """Executa o fatiamento e upload em partes"""
    upload_id = dados.get("uploadId")
    urls = dados.get("urls")
    key = dados.get("key")
    chunk_size = 5 * 1024 * 1024  # 5MB fixo conforme o Backend
    parts = []

    print(f"[MULTIPART] {os.path.basename(caminho_completo)} | {len(urls)} partes")

    try:
        with open(caminho_completo, 'rb') as f:
            for i, url in enumerate(urls):
                part_number = i + 1
                chunk = f.read(chunk_size)

                # Upload da parte (O método no S3 para partes é sempre PUT)
                # Note que não enviamos os x-amz-meta aqui, pois já foram no CreateMultipart no Back
                res = requests.put(url, data=chunk, headers={'Content-Type': content_type}, timeout=60)

                if res.status_code == 200:
                    etag = res.headers.get('ETag').replace('"', '')
                    parts.append({"partNumber": part_number, "eTag": etag})
                else:
                    return False

        # Finalização no Backend
        complete_url = args.api_url.replace("/presigned", "/complete") # Ajuste dinâmico da URL
        final_payload = {
            "uploadId": upload_id,
            "key": key,
            "parts": parts
        }

        headers = {"Authorization": f"Bearer {args.token}", "Content-Type": "application/json"}
        res_final = requests.post(f"{complete_url}?tenantId={args.tenant_id}", json=final_payload, headers=headers)

        return res_final.status_code == 200

    except Exception as e:
        print(f"[ERRO MULTIPART] {e}")
        return False

def upload_simples(url_presigned, caminho_completo, content_type, args):
    """Mantém a retrocompatibilidade com o upload via PutObject único"""
    try:
        headers = {
            'Content-Type': content_type,
            'x-amz-meta-directory_path': str(args.dir_path),
            'x-amz-meta-directory_path_id': str(args.dir_id),
            'x-amz-meta-original_file_name': os.path.basename(caminho_completo),
            'x-amz-meta-user_id': str(args.user_id),
            'x-amz-meta-tenant_id': str(args.tenant_id)
        }
        with open(caminho_completo, 'rb') as data_file:
            response = requests.put(url_presigned, data=data_file, headers=headers, timeout=300)
        return response.status_code in [200, 204]
    except Exception as e:
        print(f"[ERRO SIMPLES] {e}")
        return False

def processar_arquivo(caminho_completo, args, conn):
    if os.path.basename(caminho_completo).lower() == 'desktop.ini':
        return True

    cursor = conn.execute('SELECT retry_count FROM arquivos WHERE path = ?', (caminho_completo,))
    row = cursor.fetchone()
    retry_count = row[0] if row else 0

    upload_data, content_type = obter_dados_upload(caminho_completo, args)
    if not upload_data: return False

    success = False
    if upload_data.get("isMultipart"):
        success = upload_multipart(upload_data, caminho_completo, content_type, args)
    else:
        success = upload_simples(upload_data.get("url"), caminho_completo, content_type, args)

    if success:
        print(f"[OK] {os.path.basename(caminho_completo)}")
        return True

    conn.execute('INSERT OR REPLACE INTO arquivos (path, status, retry_count) VALUES (?, ?, ?)',
                (caminho_completo, 'FALHA', retry_count + 1))
    conn.commit()
    return False

def main():
    parser = argparse.ArgumentParser(description="Agente de Carga Confiável com Metadados S3")
    parser.add_argument('--dir', type=str, required=True, help='Diretório com arquivos para upload')
    parser.add_argument('--api-url', type=str, required=True, help='URL da API para gerar presigned URLs')
    parser.add_argument('--token', type=str, required=True, help='Token de autenticação')
    parser.add_argument('--dir-id', type=str, required=True, help='ID do diretório no sistema')
    parser.add_argument('--dir-path', type=str, required=True, help='Caminho do diretório')
    parser.add_argument('--user-id', type=str, required=True, help='ID do usuário')
    parser.add_argument('--tenant-id', type=str, required=True, help='ID do tenant')
    parser.add_argument('--workers', type=int, default=3, help='Número de workers paralelos (default: 3)')
    parser.add_argument('--db', type=str, default='carga.db', help='Arquivo de banco de dados')

    args = parser.parse_args()
    conn = init_db(args.db)

    print(f"\n[SCAN] Escaneando arquivos em: {args.dir}")
    lista_tasks = []
    for root, _, files in os.walk(args.dir):
        for name in files:
            full_path = os.path.abspath(os.path.join(root, name))
            cursor = conn.execute('SELECT status FROM arquivos WHERE path = ?', (full_path,))
            if cursor.fetchone() is None:
                lista_tasks.append(full_path)

    print(f"[INFO] Total: {len(lista_tasks)} arquivos | {args.workers} workers (3 retries por arquivo)\n")

    if len(lista_tasks) == 0:
        print("[INFO] Nenhum arquivo novo para processar.")
        conn.close()
        return

    sucesso = 0
    erro = 0
    tempo_inicio = time.time()

    # ✨ ThreadPoolExecutor com limite de workers (default: 3 para não sobrecarregar)
    with concurrent.futures.ThreadPoolExecutor(max_workers=args.workers) as executor:
        futuros = {executor.submit(processar_arquivo, p, args, conn): p for p in lista_tasks}

        for f in concurrent.futures.as_completed(futuros):
            caminho = futuros[f]
            try:
                if f.result():
                    conn.execute('INSERT OR REPLACE INTO arquivos (path, status, retry_count) VALUES (?, ?, ?)',
                                (caminho, 'SUCESSO', 0))
                    conn.commit()
                    sucesso += 1
                else:
                    erro += 1
            except Exception as e:
                print(f"[ERRO THREAD] {e}")
                erro += 1

    tempo_total = time.time() - tempo_inicio
    velocidade = len(lista_tasks) / tempo_total if tempo_total > 0 else 0

    print(f"\n{'='*50}")
    print(f"[RESULTADO] Sucesso: {sucesso}")
    print(f"[RESULTADO] Erros: {erro}")
    print(f"[RESULTADO] Total: {sucesso + erro}")
    print(f"[RESULTADO] Tempo: {tempo_total:.1f}s ({velocidade:.1f} files/s)")
    print(f"{'='*50}\n")

    conn.close()

if __name__ == "__main__":
    main()