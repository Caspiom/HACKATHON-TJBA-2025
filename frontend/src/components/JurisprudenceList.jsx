import {useEffect, useState} from 'react';
import jurisprudenceService from '../services/jurisprudenceService';

/**
 * Exemplo de componente que busca e exibe jurisprudências recentes.
 *
 * Use este componente como referência para integrar com sua interface.
 *
 * @author TechSuits - Hackathon TJBA 2025
 */
function JurisprudenceList() {
    const [documents, setDocuments] = useState([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState(null);

    useEffect(() => {
        loadRecentDocuments();
    }, []);

    const loadRecentDocuments = async () => {
        try {
            setLoading(true);
            setError(null);

            // Buscar documentos recentes
            const data = await jurisprudenceService.getRecent(9);
            setDocuments(data);

            console.log('✅ Documentos carregados:', data);
        } catch (err) {
            console.error('❌ Erro ao carregar documentos:', err);
            setError('Erro ao carregar documentos. Verifique se o backend está rodando.');
        } finally {
            setLoading(false);
        }
    };

    const handleSearch = async (searchParams) => {
        try {
            setLoading(true);
            setError(null);

            // Buscar com filtros
            const result = await jurisprudenceService.search(searchParams);
            setDocuments(result.results);

            console.log('✅ Busca realizada:', result);
        } catch (err) {
            console.error('❌ Erro na busca:', err);
            setError('Erro ao buscar documentos.');
        } finally {
            setLoading(false);
        }
    };

    if (loading) {
        return <div className="loading">Carregando documentos...</div>;
    }

    if (error) {
        return (
            <div className="error">
                <p>{error}</p>
                <button onClick={loadRecentDocuments}>Tentar novamente</button>
            </div>
        );
    }

    return (
        <div className="jurisprudence-list">
            <h2>Jurisprudências Recentes</h2>

            {/* Exemplo de filtro simples */}
            <div className="filters">
                <button onClick={() => handleSearch({categoria: 'penal'})}>
                    Filtrar por Penal
                </button>
                <button onClick={() => handleSearch({q: 'roubo'})}>
                    Buscar "roubo"
                </button>
                <button onClick={loadRecentDocuments}>
                    Limpar filtros
                </button>
            </div>

            {/* Lista de documentos */}
            <div className="documents-grid">
                {documents.length === 0 ? (
                    <p>Nenhum documento encontrado.</p>
                ) : (
                    documents.map((doc) => (
                        <div key={doc.id} className="document-card">
                            <h3>{doc.numeroProcesso}</h3>
                            <p className="relator">Relator: {doc.relator || 'N/A'}</p>
                            <p className="orgao">{doc.orgaoJulgador || 'N/A'}</p>
                            <p className="classe">{doc.classe || 'N/A'}</p>
                            <p className="data">
                                {doc.dataPublicacao
                                    ? new Date(doc.dataPublicacao).toLocaleDateString('pt-BR')
                                    : 'N/A'}
                            </p>
                            <p className="ementa">
                                {doc.ementa
                                    ? doc.ementa.substring(0, 200) + '...'
                                    : 'Ementa não disponível'}
                            </p>
                            <div className="actions">
                                <button onClick={() => window.open(doc.pdfUrl, '_blank')}>
                                    Ver PDF
                                </button>
                            </div>
                        </div>
                    ))
                )}
            </div>

            {/* Estatísticas */}
            <div className="stats">
                <p>Total de documentos: {documents.length}</p>
            </div>
        </div>
    );
}

export default JurisprudenceList;

