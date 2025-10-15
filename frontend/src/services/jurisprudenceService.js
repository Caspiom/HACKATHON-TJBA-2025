import api from './api';

/**
 * Serviço para interagir com os endpoints de jurisprudência do backend.
 * Ajustado para usar os endpoints reais implementados no Spring Boot.
 *
 * @author TechSuits - Hackathon TJBA 2025
 */
const jurisprudenceService = {
    /**
     * Busca todos os documentos indexados no banco.
     * Como não há endpoint específico ainda, usa validação para listar.
     *
     * @returns {Promise} Lista de documentos
     */
    getAll: async () => {
        try {
            const response = await api.get('/validation/check-all-categories');
            return response.data.details || [];
        } catch (error) {
            console.error('Erro ao buscar documentos:', error);
            return [];
        }
    },

    /**
     * Busca documentos por categoria.
     *
     * @param {string} category - Categoria (penal, trabalhista, família, tributário)
     * @returns {Promise} Array de documentos filtrados
     */
    getByCategory: async (category) => {
        try {
            const response = await api.get('/validation/check-all-categories');
            const details = response.data.details || [];

            if (!category) return details;

            return details.filter(doc =>
                doc.category && doc.category.toLowerCase() === category.toLowerCase()
            );
        } catch (error) {
            console.error('Erro ao buscar por categoria:', error);
            return [];
        }
    },

    /**
     * Busca estatísticas gerais dos documentos.
     *
     * @returns {Promise} Estatísticas da base de dados
     */
    getStats: async () => {
        try {
            // Busca dados de categorização
            const categoriesResponse = await api.get('/validation/check-all-categories');

            // Busca dados de prontidão
            const readyResponse = await api.get('/validation/ready-for-indexing');

            return {
                total_documents: categoriesResponse.data.total_pdfs || 0,
                categorized: categoriesResponse.data.categorized || 0,
                ready_for_indexing: readyResponse.data.ready_count || 0,
                categories: categoriesResponse.data.category_distribution || {},
                estimated_chunks: readyResponse.data.estimated_total_chunks || 0
            };
        } catch (error) {
            console.error('Erro ao buscar estatísticas:', error);
            return {
                total_documents: 0,
                categorized: 0,
                ready_for_indexing: 0,
                categories: {},
                estimated_chunks: 0
            };
        }
    },

    /**
     * Busca documentos mais recentes (simulado com os disponíveis).
     *
     * @param {number} limit - Quantidade de resultados (default: 9)
     * @returns {Promise} Array de jurisprudências
     */
    getRecent: async (limit = 9) => {
        try {
            const response = await api.get('/validation/check-all-categories');
            const details = response.data.details || [];

            // Retorna os últimos N documentos
            return details.slice(0, limit);
        } catch (error) {
            console.error('Erro ao buscar documentos recentes:', error);
            return [];
        }
    },

    /**
     * Busca documento por nome de arquivo.
     *
     * @param {string} filename - Nome do arquivo PDF
     * @returns {Promise} Documento encontrado
     */
    getByFilename: async (filename) => {
        try {
            const response = await api.get('/validation/check-all-categories');
            const details = response.data.details || [];

            const doc = details.find(d => d.filename === filename);
            return doc || null;
        } catch (error) {
            console.error(`Erro ao buscar documento ${filename}:`, error);
            return null;
        }
    },

    /**
     * Busca documentos prontos para indexação.
     *
     * @returns {Promise} Lista de documentos prontos
     */
    getReadyForIndexing: async () => {
        try {
            const response = await api.get('/validation/ready-for-indexing');
            return response.data.ready_files || [];
        } catch (error) {
            console.error('Erro ao buscar documentos prontos:', error);
            return [];
        }
    },

    /**
     * Busca avançada com filtros (usa mock data até implementação).
     *
     * @param {Object} params - Parâmetros de busca
     * @param {string} params.q - Texto de busca
     * @param {string} params.category - Categoria
     * @param {number} params.limit - Limite de resultados
     * @returns {Promise} Resultados da busca
     */
    search: async (params = {}) => {
        try {
            const response = await api.get('/validation/check-all-categories');
            let results = response.data.details || [];

            // Filtra por categoria se fornecida
            if (params.category) {
                results = results.filter(doc =>
                    doc.category && doc.category.toLowerCase() === params.category.toLowerCase()
                );
            }

            // Filtra por busca de texto nos top words (busca simples)
            if (params.q) {
                const query = params.q.toLowerCase();
                results = results.filter(doc =>
                    doc.top_3_words?.some(word => word.toLowerCase().includes(query)) ||
                    doc.filename?.toLowerCase().includes(query)
                );
            }

            // Limita resultados
            const limit = params.limit || 20;
            return results.slice(0, limit);
        } catch (error) {
            console.error('Erro ao buscar:', error);
            return [];
        }
    },

    /**
     * Gera URL para o PDF original (dados estão no servidor).
     *
     * @param {string} filename - Nome do arquivo
     * @returns {string} URL para o arquivo (endpoint futuro)
     */
    getPdfUrl: (filename) => {
        if (!filename) return '#';
        // Endpoint futuro para servir PDFs
        return `http://localhost:8080/api/pdf/download/${encodeURIComponent(filename)}`;
    },

    /**
     * Obtém texto extraído de um PDF.
     *
     * @param {string} filename - Nome do arquivo (sem extensão ou com .txt)
     * @returns {Promise} Conteúdo do texto
     */
    getTextContent: async (filename) => {
        try {
            // Remove extensão .pdf se houver e adiciona .txt
            const txtFilename = filename.replace('.pdf', '') + '.txt';

            // Endpoint futuro para servir TXTs
            const response = await api.get(`/pdf/text/${encodeURIComponent(txtFilename)}`);
            return response.data;
        } catch (error) {
            console.error(`Erro ao buscar texto do ${filename}:`, error);
            return null;
        }
    },

    /**
     * Inicia processo completo: extração + indexação.
     *
     * @returns {Promise} Resultado do processo
     */
    processAndIndex: async () => {
        try {
            // 1. Extrai PDFs
            console.log('Extraindo PDFs...');
            const extractResult = await api.post('/pdf/extract-all');

            // 2. Verifica prontidão
            console.log('Verificando prontidão...');
            const readyCheck = await api.get('/validation/ready-for-indexing');

            if (!readyCheck.data.ready_for_indexing) {
                throw new Error('Documentos não estão prontos para indexação');
            }

            // 3. Indexa documentos
            console.log('Indexando documentos...');
            const indexResult = await api.post('/validation/start-indexing');

            return {
                success: true,
                extracted: extractResult.data.success_count || 0,
                indexed: indexResult.data.success_count || 0,
                message: 'Processo completo realizado com sucesso'
            };
        } catch (error) {
            console.error('Erro no processo completo:', error);
            return {
                success: false,
                error: error.message
            };
        }
    }
};

export default jurisprudenceService;
