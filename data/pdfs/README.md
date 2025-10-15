# Estrutura de Pastas de PDFs

## 📁 Organização de Diretórios

```
data/
└── pdfs/
    ├── raw/         # PDFs brutos aguardando processamento
    ├── processed/   # PDFs já processados com sucesso
    └── failed/      # PDFs que falharam no processamento
```

## 📝 Descrição das Pastas

### `data/pdfs/raw/`

- **Propósito:** Armazena PDFs brutos do TJBA antes de qualquer processamento
- **Origem:** Scraper Python deposita PDFs aqui
- **Ação:** Aplicação monitora esta pasta e processa automaticamente
- **Exemplo:** `HC_1001212_BA.pdf`, `REsp_2170960_MG.pdf`

### `data/pdfs/processed/`

- **Propósito:** PDFs movidos após extração bem-sucedida
- **Estrutura:** Mantém o nome original + timestamp de processamento
- **Retenção:** Configurável (padrão: 30 dias)

### `data/pdfs/failed/`

- **Propósito:** PDFs com falha no processamento
- **Motivos comuns:**
    - PDF criptografado
    - PDF corrompido
    - Sem texto extraível (escaneado sem OCR)
- **Ação:** Requer análise manual ou reprocessamento

## 🚀 Como Usar

### 1. Adicionar PDFs para Processamento

```bash
# Copiar PDFs do scraper
cp /caminho/scraper/output/*.pdf /home/mavigo/Projetos/Hackathon_TJBA_2025/data/pdfs/raw/

# Ou mover diretamente
mv arquivo.pdf /home/mavigo/Projetos/Hackathon_TJBA_2025/data/pdfs/raw/
```

### 2. Processar PDFs da Pasta

```bash
# Via API
curl -X POST http://localhost:8080/api/pdf/process-queue

# Ou processar pasta específica
curl -X POST -H "Content-Type: application/json" \
  -d '{"folderPath": "/home/mavigo/Projetos/Hackathon_TJBA_2025/data/pdfs/raw"}' \
  http://localhost:8080/api/pdf/extract-folder
```

### 3. Listar PDFs Pendentes

```bash
curl http://localhost:8080/api/pdf/queue-status
```

## ⚙️ Configuração

As pastas podem ser configuradas no `application.yml`:

```yaml
app:
  pdfs:
    raw-path: ${PDF_RAW_PATH:./data/pdfs/raw}
    processed-path: ${PDF_PROCESSED_PATH:./data/pdfs/processed}
    failed-path: ${PDF_FAILED_PATH:./data/pdfs/failed}
```

## 🔄 Fluxo de Processamento

```
1. Scraper Python → data/pdfs/raw/
2. API detecta novo PDF
3. Extração de texto
4. Se sucesso → data/pdfs/processed/
5. Se falha → data/pdfs/failed/
6. Dados extraídos → PostgreSQL + pgvector
```

## 📊 Monitoramento

### Ver status da fila

```bash
ls -lh data/pdfs/raw/     # PDFs aguardando
ls -lh data/pdfs/processed/ # PDFs concluídos
ls -lh data/pdfs/failed/   # PDFs com erro
```

### Estatísticas

```bash
echo "Pendentes: $(ls data/pdfs/raw/ | wc -l)"
echo "Processados: $(ls data/pdfs/processed/ | wc -l)"
echo "Falhas: $(ls data/pdfs/failed/ | wc -l)"
```

## 🛠️ Manutenção

### Reprocessar PDFs com falha

```bash
# Mover de volta para raw
mv data/pdfs/failed/*.pdf data/pdfs/raw/

# Ou endpoint específico
curl -X POST http://localhost:8080/api/pdf/retry-failed
```

### Limpar PDFs processados antigos

```bash
# Remover processados há mais de 30 dias
find data/pdfs/processed/ -name "*.pdf" -mtime +30 -delete
```

## 🔒 Permissões

Garanta que a aplicação tem permissão de leitura/escrita:

```bash
chmod -R 755 data/pdfs/
chown -R $USER:$USER data/pdfs/
```

## 📝 Boas Práticas

1. ✅ Scraper deve depositar PDFs em `raw/`
2. ✅ Nunca deletar de `raw/` manualmente durante processamento
3. ✅ Revisar periodicamente pasta `failed/`
4. ✅ Fazer backup de `processed/` antes de limpar
5. ✅ Usar nomes de arquivo únicos (incluir timestamp ou UUID)

---

**Última Atualização:** 2025-10-11  
**Responsável:** TechSuits - Hackathon TJBA 2025

