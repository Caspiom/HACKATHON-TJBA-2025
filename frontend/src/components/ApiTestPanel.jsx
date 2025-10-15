import {useState} from 'react';
import apiService from '../services/apiService';
import jurisprudenceService from '../services/jurisprudenceService';

/**
 * Componente de teste para validar conexão Frontend ↔️ Backend
 *
 * @author TechSuits - Hackathon TJBA 2025
 */
const ApiTestPanel = () => {
    const [logs, setLogs] = useState([]);
    const [loading, setLoading] = useState(false);

    const addLog = (message, type = 'info') => {
        const timestamp = new Date().toLocaleTimeString();
        setLogs(prev => [...prev, {timestamp, message, type}]);
    };

    // Teste 1: Health Check
    const testHealthCheck = async () => {
        setLoading(true);
        try {
            addLog('🔍 Testando health check...', 'info');
            const result = await apiService.healthCheck();
            addLog(`✅ Backend está online! Status: ${result.status}`, 'success');
        } catch (error) {
            addLog(`❌ Erro: ${error.message}`, 'error');
        }
        setLoading(false);
    };

    // Teste 2: Buscar Documentos
    const testGetDocuments = async () => {
        setLoading(true);
        try {
            addLog('📄 Buscando documentos...', 'info');
            const docs = await jurisprudenceService.getAll();
            addLog(`✅ ${docs.length} documentos encontrados`, 'success');

            if (docs.length > 0) {
                addLog(`📋 Exemplo: ${docs[0].filename}`, 'info');
            }
        } catch (error) {
            addLog(`❌ Erro: ${error.message}`, 'error');
        }
        setLoading(false);
    };

    // Teste 3: Estatísticas
    const testGetStats = async () => {
        setLoading(true);
        try {
            addLog('📊 Buscando estatísticas...', 'info');
            const stats = await jurisprudenceService.getStats();
            addLog(`✅ Total: ${stats.total_documents} | Categorizados: ${stats.categorized}`, 'success');

            const categories = Object.entries(stats.categories);
            if (categories.length > 0) {
                categories.forEach(([cat, count]) => {
                    addLog(`   📁 ${cat}: ${count}`, 'info');
                });
            }
        } catch (error) {
            addLog(`❌ Erro: ${error.message}`, 'error');
        }
        setLoading(false);
    };

    // Teste 4: Buscar por Categoria
    const testGetByCategory = async () => {
        setLoading(true);
        try {
            addLog('🏷️ Buscando documentos da categoria "penal"...', 'info');
            const docs = await jurisprudenceService.getByCategory('penal');
            addLog(`✅ ${docs.length} documentos penais encontrados`, 'success');
        } catch (error) {
            addLog(`❌ Erro: ${error.message}`, 'error');
        }
        setLoading(false);
    };

    // Teste 5: Verificar Categorização
    const testCheckCategories = async () => {
        setLoading(true);
        try {
            addLog('🔍 Verificando categorização...', 'info');
            const result = await apiService.checkAllCategories();
            addLog(`✅ ${result.categorized}/${result.total_pdfs} documentos categorizados`, 'success');

            if (result.not_categorized > 0) {
                addLog(`⚠️ ${result.not_categorized} documentos sem categoria`, 'warning');
            }
        } catch (error) {
            addLog(`❌ Erro: ${error.message}`, 'error');
        }
        setLoading(false);
    };

    // Teste 6: Verificar Prontidão
    const testCheckReady = async () => {
        setLoading(true);
        try {
            addLog('🔍 Verificando prontidão para indexação...', 'info');
            const result = await apiService.checkReadyForIndexing();

            if (result.ready_for_indexing) {
                addLog(`✅ Pronto! ${result.ready_count} documentos prontos`, 'success');
                addLog(`   📦 Chunks estimados: ${result.estimated_total_chunks}`, 'info');
            } else {
                addLog(`⚠️ Não pronto. ${result.not_ready_count} documentos pendentes`, 'warning');
            }
        } catch (error) {
            addLog(`❌ Erro: ${error.message}`, 'error');
        }
        setLoading(false);
    };

    // Teste 7: Status do Modelo ML
    const testModelStatus = async () => {
        setLoading(true);
        try {
            addLog('🤖 Verificando status do modelo ML...', 'info');
            const result = await apiService.getModelStatus();

            if (result.model_trained) {
                addLog(`✅ Modelo treinado!`, 'success');
                addLog(`   📁 Path: ${result.model_path}`, 'info');
            } else {
                addLog(`⚠️ Modelo não treinado ainda`, 'warning');
            }
        } catch (error) {
            addLog(`❌ Erro: ${error.message}`, 'error');
        }
        setLoading(false);
    };

    // Teste Completo
    const runAllTests = async () => {
        setLogs([]);
        addLog('🚀 Iniciando testes completos...', 'info');
        addLog('━━━━━━━━━━━━━━━━━━━━━━━━━━━━', 'info');

        await testHealthCheck();
        await new Promise(r => setTimeout(r, 500));

        await testGetDocuments();
        await new Promise(r => setTimeout(r, 500));

        await testGetStats();
        await new Promise(r => setTimeout(r, 500));

        await testCheckCategories();
        await new Promise(r => setTimeout(r, 500));

        await testCheckReady();
        await new Promise(r => setTimeout(r, 500));

        await testModelStatus();

        addLog('━━━━━━━━━━━━━━━━━━━━━━━━━━━━', 'info');
        addLog('✅ Todos os testes concluídos!', 'success');
    };

    const clearLogs = () => setLogs([]);

    const getLogColor = (type) => {
        switch (type) {
            case 'success':
                return '#10b981';
            case 'error':
                return '#ef4444';
            case 'warning':
                return '#f59e0b';
            default:
                return '#6b7280';
        }
    };

    return (
        <div style={styles.container}>
            <h2 style={styles.title}>🔌 Painel de Testes API</h2>

            <div style={styles.buttonGrid}>
                <button onClick={testHealthCheck} disabled={loading} style={styles.button}>
                    🔍 Health Check
                </button>
                <button onClick={testGetDocuments} disabled={loading} style={styles.button}>
                    📄 Buscar Docs
                </button>
                <button onClick={testGetStats} disabled={loading} style={styles.button}>
                    📊 Estatísticas
                </button>
                <button onClick={testGetByCategory} disabled={loading} style={styles.button}>
                    🏷️ Por Categoria
                </button>
                <button onClick={testCheckCategories} disabled={loading} style={styles.button}>
                    ✅ Verificar Categorias
                </button>
                <button onClick={testCheckReady} disabled={loading} style={styles.button}>
                    📦 Verificar Prontidão
                </button>
                <button onClick={testModelStatus} disabled={loading} style={styles.button}>
                    🤖 Status ML
                </button>
                <button onClick={runAllTests} disabled={loading} style={{...styles.button, ...styles.primaryButton}}>
                    🚀 Testar Tudo
                </button>
            </div>

            <div style={styles.actions}>
                <button onClick={clearLogs} disabled={loading} style={styles.clearButton}>
                    🗑️ Limpar Logs
                </button>
                <span style={styles.status}>
          {loading ? '⏳ Processando...' : '✅ Pronto'}
        </span>
            </div>

            <div style={styles.logContainer}>
                <div style={styles.logHeader}>📋 Logs</div>
                <div style={styles.logContent}>
                    {logs.length === 0 ? (
                        <div style={styles.emptyLog}>
                            Nenhum teste executado ainda. Clique em um botão acima para começar!
                        </div>
                    ) : (
                        logs.map((log, idx) => (
                            <div key={idx} style={styles.logEntry}>
                                <span style={styles.timestamp}>[{log.timestamp}]</span>
                                <span style={{...styles.logMessage, color: getLogColor(log.type)}}>
                  {log.message}
                </span>
                            </div>
                        ))
                    )}
                </div>
            </div>

            <div style={styles.info}>
                <p><strong>Backend:</strong> http://localhost:8080</p>
                <p><strong>Frontend:</strong> http://localhost:5173</p>
                <p><strong>Documentação:</strong> /frontend/ENDPOINTS.md</p>
            </div>
        </div>
    );
};

const styles = {
    container: {
        padding: '20px',
        maxWidth: '1200px',
        margin: '0 auto',
        fontFamily: 'system-ui, -apple-system, sans-serif',
    },
    title: {
        fontSize: '24px',
        fontWeight: 'bold',
        marginBottom: '20px',
        color: '#1f2937',
    },
    buttonGrid: {
        display: 'grid',
        gridTemplateColumns: 'repeat(auto-fit, minmax(150px, 1fr))',
        gap: '10px',
        marginBottom: '20px',
    },
    button: {
        padding: '12px 16px',
        fontSize: '14px',
        fontWeight: '500',
        border: '1px solid #d1d5db',
        borderRadius: '8px',
        backgroundColor: 'white',
        cursor: 'pointer',
        transition: 'all 0.2s',
        whiteSpace: 'nowrap',
    },
    primaryButton: {
        backgroundColor: '#3b82f6',
        color: 'white',
        border: 'none',
    },
    actions: {
        display: 'flex',
        justifyContent: 'space-between',
        alignItems: 'center',
        marginBottom: '20px',
    },
    clearButton: {
        padding: '8px 16px',
        fontSize: '14px',
        border: '1px solid #ef4444',
        borderRadius: '6px',
        backgroundColor: 'white',
        color: '#ef4444',
        cursor: 'pointer',
    },
    status: {
        fontSize: '14px',
        fontWeight: '500',
        color: '#6b7280',
    },
    logContainer: {
        border: '1px solid #d1d5db',
        borderRadius: '8px',
        overflow: 'hidden',
        marginBottom: '20px',
    },
    logHeader: {
        padding: '12px',
        backgroundColor: '#f3f4f6',
        fontWeight: '600',
        fontSize: '14px',
        borderBottom: '1px solid #d1d5db',
    },
    logContent: {
        padding: '12px',
        backgroundColor: '#1f2937',
        color: '#f9fafb',
        fontFamily: 'monospace',
        fontSize: '13px',
        minHeight: '400px',
        maxHeight: '600px',
        overflowY: 'auto',
    },
    emptyLog: {
        textAlign: 'center',
        color: '#9ca3af',
        padding: '40px',
    },
    logEntry: {
        marginBottom: '4px',
        lineHeight: '1.6',
    },
    timestamp: {
        color: '#9ca3af',
        marginRight: '8px',
    },
    logMessage: {
        fontWeight: '400',
    },
    info: {
        padding: '16px',
        backgroundColor: '#f0f9ff',
        borderRadius: '8px',
        fontSize: '14px',
        lineHeight: '1.8',
    },
};

export default ApiTestPanel;

