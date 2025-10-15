# 🔌 Endpoints da API - Frontend ↔️ Backend

## 📡 Configuração Base

- **Base URL:** `http://localhost:8080/api`
- **Headers:** `Content-Type: application/json`
- **Timeout:** 30 segundos

---

## ✅ Endpoints Implementados e Funcionando

### 📄 **PDF Processing**

#### 1. Extrair Todos os PDFs

```javascript
POST / api / pdf / extract - all
```

**Frontend:** `apiService.extractAllPdfs()`

**Resposta:**

```json
{
  "total_processed": 10,
  "success_count": 10,
  "failed_count": 0,
  "results": [
    ...
  ]
}
```

#### 2. Processar Pasta Específica

```javascript
POST /api/pdf/process-folder
Body: { "folderPath": "data/pdfs/raw" }
```

**Frontend:** `apiService.processPdfFolder(path)`

---

### 🏷️ **Validação e Categorização**

#### 3. Verificar Categorização

```javascript
GET / api / validation / check - all - categories
```

**Frontend:**

- `apiService.checkAllCategories()`
- `jurisprudenceService.getAll()`
- `jurisprudenceService.getByCategory(category)`

**Resposta:**

```json
{
  "total_pdfs": 10,
  "categorized": 10,
  "not_categorized": 0,
  "category_distribution": {
    "penal": 8,
    "trabalhista": 2
  },
  "details": [
    {
      "filename": "documento.pdf",
      "category": "penal",
      "scores": {...},
      "top_3_words": ["crime", "pena", "sentença"],
      "text_length": 45000,
      "is_categorized": true
    }
  ]
}
```

#### 4. Verificar Prontidão para Indexação

```javascript
GET / api / validation / ready -
for-indexing
```

**Frontend:**

- `apiService.checkReadyForIndexing()`
- `jurisprudenceService.getReadyForIndexing()`

**Resposta:**

```json
{
  "total_pdfs": 10,
  "ready_count": 10,
  "not_ready_count": 0,
  "ready_for_indexing": true,
  "estimated_total_chunks": 466,
  "ready_files": [
    ...
  ]
}
```

#### 5. Iniciar Indexação

```javascript
POST / api / validation / start - indexing
```

**Frontend:** `apiService.startIndexing()`

**Resposta:**

```json
{
  "total_processed": 10,
  "success_count": 10,
  "failed_count": 0,
  "message": "10 documentos indexados com sucesso",
  "results": [
    {
      "filename": "documento.pdf",
      "success": true,
      "document_id": "uuid-aqui",
      "category": "penal",
      "text_length": 45000
    }
  ]
}
```

---

### 🤖 **Machine Learning**

#### 6. Treinar Modelo

```javascript
POST / api / ml / train
```

**Frontend:** `apiService.trainModel()`

**Resposta:**

```json
{
  "success": true,
  "message": "Modelo treinado com sucesso com 10 documentos",
  "metrics": {
    "accuracy": 0.92,
    "training_samples": 10,
    "categories": ["penal", "trabalhista", "família", "tributário"]
  },
  "model_path": "data/models/tfidf_model.pkl"
}
```

#### 7. Status do Modelo

```javascript
GET / api / ml / status
```

**Frontend:** `apiService.getModelStatus()`

---

### 📊 **Monitoramento**

#### 8. Health Check

```javascript
GET /actuator/health
```

**Frontend:** `apiService.healthCheck()`

---

## 🚧 Endpoints Futuros (A Implementar)

### 🔍 **Busca**

```javascript
POST /api/search
Body: {
  "query": "roubo majorado",
  "limit": 20,
  "filters": {
    "category": "penal",
    "startDate": "2024-01-01",
    "endDate": "2025-12-31"
  }
}
```

**Frontend:** `apiService.searchDocuments(query, filters)`

### 📥 **Download de PDFs**

```javascript
GET / api / pdf / download / {filename}
```

**Frontend:** `jurisprudenceService.getPdfUrl(filename)`

### 📝 **Obter Texto Extraído**

```javascript
GET / api / pdf / text / {filename}
```

**Frontend:** `jurisprudenceService.getTextContent(filename)`

---

## 🎯 Como Usar no Frontend

### Exemplo 1: Buscar Todos os Documentos

```javascript
import jurisprudenceService from '@/services/jurisprudenceService';

// Buscar todos
const documents = await jurisprudenceService.getAll();

// Buscar por categoria
const penalDocs = await jurisprudenceService.getByCategory('penal');

// Buscar estatísticas
const stats = await jurisprudenceService.getStats();
console.log(`Total: ${stats.total_documents}`);
```

### Exemplo 2: Processar PDFs

```javascript
import apiService from '@/services/apiService';

// Extrair todos os PDFs
const result = await apiService.extractAllPdfs();
console.log(`${result.success_count} PDFs processados`);

// Verificar categorização
const categories = await apiService.checkAllCategories();
console.log(categories.category_distribution);

// Indexar documentos
const indexResult = await apiService.startIndexing();
console.log(indexResult.message);
```

### Exemplo 3: Processo Completo (Extração + Indexação)

```javascript
import jurisprudenceService from '@/services/jurisprudenceService';

const result = await jurisprudenceService.processAndIndex();
if (result.success) {
    console.log(`${result.indexed} documentos indexados!`);
} else {
    console.error(result.error);
}
```

### Exemplo 4: Treinar ML

```javascript
import apiService from '@/services/apiService';

// Treinar modelo
const trainResult = await apiService.trainModel();
console.log(`Acurácia: ${trainResult.metrics.accuracy}`);

// Ver status
const status = await apiService.getModelStatus();
console.log(`Modelo treinado: ${status.model_trained}`);
```

---

## 🔄 Fluxo de Integração Completo

```javascript
// 1. Verificar saúde da API
const health = await apiService.healthCheck();
console.log('Backend:', health.status);

// 2. Processar PDFs da pasta raw
const extract = await apiService.extractAllPdfs();
console.log(`${extract.success_count} PDFs extraídos`);

// 3. Verificar categorização
const categories = await apiService.checkAllCategories();
console.log('Categorias:', categories.category_distribution);

// 4. Verificar prontidão
const ready = await apiService.checkReadyForIndexing();
if (ready.ready_for_indexing) {
    console.log('Pronto para indexar!');

    // 5. Indexar
    const index = await apiService.startIndexing();
    console.log(`${index.success_count} documentos indexados`);
}

// 6. Treinar ML (primeira vez)
const train = await apiService.trainModel();
console.log('Modelo treinado:', train.success);

// 7. Buscar documentos
const docs = await jurisprudenceService.getAll();
console.log(`Total de documentos: ${docs.length}`);
```

---

## ✨ Melhorias Aplicadas

### ✅ O que foi corrigido:

1. **apiService.js** → Endpoints corretos do backend real
2. **jurisprudenceService.js** → Usa endpoints que existem (não `/jurisprudence/*`)
3. **Integração real** → Frontend conecta com Spring Boot funcionando
4. **Fallbacks** → Retorna arrays vazios se endpoint não existe ainda
5. **Documentação** → Funções JSDoc completas

### 🎯 Como os serviços funcionam agora:

- **getAll()** → Usa `/validation/check-all-categories` e retorna `details[]`
- **getByCategory()** → Filtra localmente os resultados por categoria
- **getStats()** → Combina dados de validação e prontidão
- **search()** → Busca simples nas palavras-chave até implementar endpoint dedicado
- **processAndIndex()** → Executa fluxo completo: extração → validação → indexação

---

## 🚀 Testando a Conexão

```bash
# Terminal 1 - Backend
mvn spring-boot:run

# Terminal 2 - Frontend
cd frontend
npm run dev

# Terminal 3 - Testar
curl http://localhost:8080/api/validation/check-all-categories
```

**No navegador (Console):**

```javascript
// Importar serviços
import apiService from './services/apiService';
import jurisprudenceService from './services/jurisprudenceService';

// Testar conexão
await apiService.healthCheck();

// Buscar documentos
const docs = await jurisprudenceService.getAll();
console.log(docs);
```

---

**🎉 Endpoints corrigidos e prontos para uso!**

