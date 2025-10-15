import axios from 'axios';

/**
 * Instância configurada do Axios para comunicação com o backend Spring Boot.
 *
 * Base URL: http://localhost:8080/api
 * Timeout: 30 segundos
 *
 * @author TechSuits - Hackathon TJBA 2025
 */
const api = axios.create({
    baseURL: 'http://localhost:8080/api',
    timeout: 30000, // 30 segundos
    headers: {
        'Content-Type': 'application/json',
    },
});

/**
 * Interceptor de requisição para adicionar configurações adicionais.
 */
api.interceptors.request.use(
    (config) => {
        // Adicionar token de autenticação se existir
        const token = localStorage.getItem('authToken');
        if (token) {
            config.headers.Authorization = `Bearer ${token}`;
        }

        console.log(`[API] ${config.method?.toUpperCase()} ${config.url}`);
        return config;
    },
    (error) => {
        console.error('[API] Erro na requisição:', error);
        return Promise.reject(error);
    }
);

/**
 * Interceptor de resposta para tratamento de erros.
 */
api.interceptors.response.use(
    (response) => {
        console.log(`[API] Resposta recebida:`, response.status);
        return response;
    },
    (error) => {
        if (error.response) {
            // Servidor respondeu com erro
            console.error('[API] Erro do servidor:', error.response.status, error.response.data);

            // Tratamento específico de erros
            switch (error.response.status) {
                case 401:
                    console.error('[API] Não autorizado - redirecionando para login');
                    // localStorage.removeItem('authToken');
                    // window.location.href = '/login';
                    break;
                case 404:
                    console.error('[API] Recurso não encontrado');
                    break;
                case 500:
                    console.error('[API] Erro interno do servidor');
                    break;
                default:
                    console.error('[API] Erro:', error.response.status);
            }
        } else if (error.request) {
            // Requisição foi feita mas não houve resposta
            console.error('[API] Sem resposta do servidor:', error.request);
            console.error('[API] Verifique se o backend está rodando em http://localhost:8080');
        } else {
            // Erro ao configurar a requisição
            console.error('[API] Erro ao configurar requisição:', error.message);
        }

        return Promise.reject(error);
    }
);

export default api;

