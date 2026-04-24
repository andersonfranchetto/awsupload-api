# 📁 MyDocs AWS Upload API

API responsável pelo **upload**, **download** e **edição de arquivos** no ecossistema MyDocs.  
Este serviço integra com **AWS S3**, **OnlyOffice Document Server**, **RabbitMQ/BullMQ** (upload assíncrono)  
e fornece endpoints para edição segura de documentos.

---

## 🚀 Funcionalidades Principais

- ✅ Upload assíncrono de arquivos e diretórios para o AWS S3
- ✅ Geração de URL protegida para edição OnlyOffice
- ✅ Proxy OnlyOffice (sem expor o S3 diretamente)
- ✅ Callback do OnlyOffice para salvar alterações
- ✅ Download de arquivos via Base64
- ✅ Download de arquivos via stream (attachment)
- ✅ Autenticação via Bearer JWT

---

## 📌 Requisitos

- Java 17+
- Spring Boot
- AWS S3 configurado
- Token JWT válido

---

## 🔐 Autenticação

Todas as rotas (exceto `/onlyoffice/proxy`) exigem header: `Authorization: Bearer <token>`


---

## 📂 **Endpoints da API**

Base URL (ambiente local):

http://localhost:8082

---

## 🔧 **OnlyOffice Editor**

### 📌 **Gerar URL de edição**
`POST /api/v1/onlyoffice/edit-url`

Gera a configuração completa para abrir o editor OnlyOffice.

### Payload
```json
{
  "fileKey": "documento.docx",
  "path": "documentos/2024"
}

```

### Resposta

Retorna:

* URL do arquivo no S3
* Config do editor
* Token JWT OnlyOffice

---

### 📌 Callback do OnlyOffice

`POST /api/v1/onlyoffice/callback?key=<fileKey>`

* Recebe notificações de edição do DocumentServer.
    * Usado pelo OnlyOffice para salvar a nova versão do arquivo.

## 📌 Proxy OnlyOffice (GET)

`GET /api/v1/onlyoffice/proxy?key=<fileKey>`

* Encaminha requests para o DocumentServer.
  * Usado para evitar que o browser acesse o S3 diretamente.

---
  
## 📥 Download de Arquivos

### 📌 Download como Base64

`POST /api/v1/download/base64`

### Body

```json
{
  "fileKey": "documento.docx",
  "path": "documentos/2024"
}
```
### Response

```json
{
  "base64": "<...>",
  "contentLength": 12345,
  "contentType": "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
}
```

## 📌 Download como arquivo (attachment)

`POST /api/v1/download/attachment`

* Retorna o arquivo binário para download direto.

### Retorno:

* Content-Disposition: attachment; filename="documento.docx"

---

## ⬆️ Upload para AWS S3

* Uploads são assíncronos e processados via fila.
  📌 Upload de arquivo único

POST /api/v1/aws/upload-file/async

### Form-Data:
|Campo|Tipo|Obrigatório|Descrição|
|---|---|---|---|
|file|binary|✅|Arquivo a enviar|
|data|JSON||Informações do diretório|


### Exemplo `data`

```json
{
  "directory": {
    "id": "123",
    "path": "documentos/2024"
  }
}
```

---

## 📌 Upload de múltiplos arquivos (diretório)

`POST /api/v1/aws/upload-directory/async`

* Retorna: StatusOnly

### Form-Data:
| Campo |Tipo|Obrigatório| Descrição                     |
|-------|---|---|-------------------------------|
| files |list[binary]|✅| Arquivos a enviar             |
|data|JSON|| Informações do diretório raíz |

---

## 🧩 Modelos Importantes

✅ `FileUrlRequestDto`

```json
{
  "fileKey": "documento.docx",
  "path": "documentos/2024"
}
```

✅ `UploadJobDataDto`

```json
{
  "directory": {
    "id": "123",
    "path": "documentos/2024"
  }
}
```

✅ `OnlyOfficeUrlResponseDto`

```json
{
  "description":{
    "document": "Object",
    "editorConfig": "Object",
    "token": "String"
  }
}
```

---

## 🛠️ Execução Local

`./mvn spring-boot:run`

## Swagger disponível em:
http://localhost:8082/swagger-ui.html

## ✅ Exportar para Postman

`http://localhost:8082/v3/api-docs`

## 📄 Licença

MyDocs © 2025 — Uso interno.