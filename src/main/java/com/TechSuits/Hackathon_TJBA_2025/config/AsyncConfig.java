package com.TechSuits.Hackathon_TJBA_2025.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/**
 * Configuração de processamento assíncrono para a aplicação.
 * <p>
 * Esta classe configura o pool de threads utilizado para processar
 * múltiplos arquivos PDF em paralelo, melhorando significativamente
 * a performance ao lidar com grandes volumes de documentos.
 * <p>
 * A anotação @EnableAsync ativa o suporte a métodos assíncronos no Spring,
 * permitindo o uso da anotação @Async em métodos de serviço.
 *
 * @author TechSuits - Hackathon TJBA 2025
 */
@Configuration
@EnableAsync
public class AsyncConfig {

    /**
     * Configura o executor de threads para processamento assíncrono de PDFs.
     *
     * O pool de threads é dimensionado automaticamente baseado no número
     * de processadores disponíveis na máquina:
     * - Core pool size: mínimo de 2 threads ou número de processadores
     * - Max pool size: mínimo de 4 threads ou 2x o número de processadores
     * - Queue capacity: 500 tarefas em espera
     *
     * Este dimensionamento garante:
     * - Utilização eficiente dos recursos em servidores com múltiplos núcleos
     * - Performance mínima garantida mesmo em ambientes com poucos recursos
     * - Capacidade de enfileirar tarefas durante picos de processamento
     *
     * @return Executor configurado para processamento de PDFs
     */
    @Bean(name = "pdfExecutor")
    public Executor pdfExecutor() {
        ThreadPoolTaskExecutor ex = new ThreadPoolTaskExecutor();

        // Define número mínimo de threads ativas (mínimo 2, ou número de CPUs)
        ex.setCorePoolSize(Math.max(2, Runtime.getRuntime().availableProcessors()));

        // Define número máximo de threads (mínimo 4, ou 2x número de CPUs)
        ex.setMaxPoolSize(Math.max(4, Runtime.getRuntime().availableProcessors() * 2));

        // Define capacidade da fila de tarefas aguardando processamento
        ex.setQueueCapacity(500);

        // Define prefixo para identificar threads deste executor nos logs
        ex.setThreadNamePrefix("pdf-");

        // Inicializa o executor
        ex.initialize();

        return ex;
    }
}
