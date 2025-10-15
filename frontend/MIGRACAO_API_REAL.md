# 🔄 Migração de Mock Data para API Real

## ✅ Alterações Realizadas

### 📄 **JurisprudenciaScreen.jsx** - Corrigido completamente

#### O que foi mudado:

1. **❌ ANTES (Mock Data):**

```javascript
import {mockApiResults} from '../../mockData';

const handleSearch = async (query) => {
    await new Promise(resolve => setTimeout(resolve, 1500));
    const data = mockApiResults; // Usando dados mocados
    setSearchResults(data);
};
```

2. **✅ AGORA (API Real):**

```javascript
import jurisprudenceService from '../../services/jurisprudenceService';

const handleSearch = async (query) => {
    const results = await jurisprudenceService.search({
        q: query,
        limit: 20
    });

    // Mapeia dados da API para o formato do frontend
    const formattedResults = results.map(doc => ({
        id: doc.filename,
        numeroProcesso: doc.filename.replace('.pdf', ''),
        categoria: doc.category,
        ementa: doc.top_3_words.join(', '),
        // ... outros campos
    }));

    setSearchResults(formattedResults);
};
```

### 🆕 Funcionalidades Adicionadas:

#### 1. **Carregamento Inicial Automático**

```javascript
useEffect(() => {
    loadInitialDocuments(); // Carrega 9 documentos ao abrir a página
}, []);
```

#### 2. **Busca Real na API**

- Conecta com `http://localhost:8080/api/validation/check-all-categories`
- Filtra documentos por palavra-chave nos `top_3_words`
- Retorna até 20 resultados

#### 3. **Tratamento de Erros**

```javascript
try {
    const results = await jurisprudenceService.search({q: query});
    // ...
} catch (err) {
    setError('Erro ao realizar busca. Verifique se o backend está rodando.');
}
```

#### 4. **Mensagens de Estado**

- ⏳ "Buscando... Conectando ao backend"
- ✅ Resultados exibidos
- ❌ "Nenhum resultado encontrado"
- ⚠️ "Erro ao conectar com backend"

### 🗺️ Mapeamento de Dados

**Da API do Backend → Para o Frontend:**

```javascript
// Dados que vêm do backend:
{
    "filename"
:
    "20251011_231444_tjba_abc123.pdf",
        "category"
:
    "penal",
        "top_3_words"
:
    ["crime", "pena", "sentença"],
        "text_length"
:
    45000,
        "scores"
:
    {
        "penal"
    :
        124, "trabalhista"
    :
        0
    }
}

// Transformados para:
{
    "id"
:
    "20251011_231444_tjba_abc123.pdf",
        "numeroProcesso"
:
    "20251011_231444_tjba_abc123",
        "dataPublicacao"
:
    "12/10/2025",
        "orgaoJulgador"
:
    "TJBA",
        "relator"
:
    "N/A",
        "classe"
:
    "penal",
        "ementa"
:
    "Palavras-chave: crime, pena, sentença",
        "categoria"
:
    "penal",
        "filename"
:
    "20251011_231444_tjba_abc123.pdf",
        "textLength"
:
    45000,
        "scores"
:
    {
        "penal"
    :
        124
    }
,
    "pdfUrl"
:
    "http://localhost:8080/api/pdf/download/20251011_231444_tjba_abc123.pdf"
}
```

---

## 🚀 Como Testar Agora

### 1. **Certifique-se que o backend está rodando:**

```bash
# Terminal 1
mvn spring-boot:run
```

### 2. **Inicie o frontend:**

```bash
# Terminal 2
cd frontend
npm run dev
```

### 3. **Acesse a aplicação:**

```
http://localhost:5173
```

### 4. **Teste os cenários:**

#### ✅ **Cenário 1: Carregamento Inicial**

- Abra a página
- Deve carregar automaticamente os 9 documentos mais recentes
- Verifica se aparece "Buscando..." e depois os cards

#### ✅ **Cenário 2: Busca por Palavra**

- Digite uma palavra (ex: "crime", "roubo", "codigo")
- Clique em pesquisar
- Deve retornar documentos que contêm essa palavra nas keywords

#### ✅ **Cenário 3: Busca Vazia**

- Limpe o campo de busca
- Clique em pesquisar
- Deve recarregar os documentos iniciais

#### ✅ **Cenário 4: Backend Offline**

- Pare o backend (`Ctrl+C` no terminal do Maven)
- Tente fazer uma busca
- Deve exibir mensagem de erro: "Erro ao realizar busca. Verifique se o backend está rodando."

---

## 🔍 Endpoints Utilizados

### Principais chamadas da tela:

1. **Carregamento inicial:**
   ```
   GET /api/validation/check-all-categories
   → Retorna lista de documentos
   → Pega os primeiros 9
   ```

2. **Busca:**
   ```
   GET /api/validation/check-all-categories
   → Retorna todos os documentos
   → Filtra localmente por palavra-chave
   → Retorna até 20 resultados
   ```

---

## 📊 Fluxo Completo da Busca

```mermaid
Frontend (React)
    ↓
    Usuário digita "crime"
    ↓
jurisprudenceService.search({ q: "crime" })
    ↓
api.get('/validation/check-all-categories')
    ↓
Backend Spring Boot (http://localhost:8080)
    ↓
PostgreSQL + CategoryService
    ↓
Retorna JSON com todos os documentos
    ↓
Frontend filtra por "crime" nos top_3_words
    ↓
Mapeia para formato do componente ResultsDisplay
    ↓
Exibe cards na tela
```

---

## 🎯 Dados Reais Agora Disponíveis

Com o backend rodando e PDFs processados, você terá:

- ✅ **Filenames reais** dos PDFs
- ✅ **Categorias reais** (penal, trabalhista, família, tributário)
- ✅ **Top 3 palavras-chave** de cada documento
- ✅ **Tamanho do texto** extraído
- ✅ **Scores de categorização** do ML

---

## 🔧 Troubleshooting

### Problema: "Nenhum resultado encontrado"

**Solução:** Verifique se há PDFs processados:

```bash
curl http://localhost:8080/api/validation/check-all-categories | jq .total_pdfs
```

### Problema: "Erro ao conectar com backend"

**Solução:** Verifique se o backend está rodando:

```bash
curl http://localhost:8080/actuator/health
```

### Problema: Console mostra "CORS error"

**Solução:** Já configurado no backend! Mas se precisar, adicione em `application.yml`:

```yaml
spring:
  web:
    cors:
      allowed-origins: "http://localhost:5173"
```

---

## ✨ Próximos Passos (Opcional)

### 1. **Adicionar Filtros por Categoria**

Criar botões para filtrar:

```javascript
const filterByCategory = async (category) => {
    const docs = await jurisprudenceService.getByCategory(category);
    setSearchResults(formatDocs(docs));
};
```

### 2. **Paginação**

```javascript
const [page, setPage] = useState(0);
const [totalPages, setTotalPages] = useState(0);

// Buscar página específica
const results = await jurisprudenceService.search({
    q: query,
    page: page,
    size: 9
});
```

### 3. **Ordenação**

```javascript
// Ordenar por categoria, data, tamanho do texto
const sortedResults = results.sort((a, b) =>
    b.textLength - a.textLength
);
```

---

## 🎉 Resumo

**Antes:** Frontend usava `mockApiResults` → dados falsos, busca simulada  
**Agora:** Frontend usa `jurisprudenceService` → dados reais do PostgreSQL via Spring Boot

**Resultado:** Aplicação totalmente funcional e conectada ao backend! 🚀

---

**Última atualização:** 12/10/2025  
**Autor:** TechSuits - Hackathon TJBA 2025

