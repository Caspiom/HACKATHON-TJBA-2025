import base64
import certifi
import json
import os
import re
import requests
import time
from bs4 import BeautifulSoup
# --- IMPORTANTE: SOLUÇÃO PARA O ERRO DE SSL ---
# Esta linha é necessária apenas se você optar por usar 'verify=False'.
# Com 'certifi', ela não é estritamente necessária, mas mantemos por segurança.
from requests.packages.urllib3.exceptions import InsecureRequestWarning
# --- Novas importações para o Selenium ---
from selenium import webdriver
from selenium.webdriver.common.by import By
from selenium.webdriver.common.keys import Keys
from selenium.webdriver.firefox.options import Options as FirefoxOptions
# Importações específicas para o Firefox
from selenium.webdriver.firefox.service import Service as FirefoxService
from selenium.webdriver.support import expected_conditions as EC
from selenium.webdriver.support.ui import WebDriverWait
from webdriver_manager.firefox import GeckoDriverManager

requests.packages.urllib3.disable_warnings(InsecureRequestWarning)
# --------------------------------------------------


# --- CONFIGURAÇÃO ---
termo_pesquisa = "roubo majorado"

# Caminho correto para a pasta raw do projeto principal
PROJETO_ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
pasta_downloads_raw = os.path.join(PROJETO_ROOT, "data", "pdfs", "raw")

print(f"📁 Diretório do projeto: {PROJETO_ROOT}")
print(f"📁 PDFs serão salvos em: {pasta_downloads_raw}")


# --------------------

def baixar_jurisprudencia_stj(termo, pasta):
    """
    Função principal que realiza a busca e o download dos PDFs do STJ.
    """
    if not os.path.exists(pasta):
        os.makedirs(pasta)
        print(f"Pasta '{pasta}' criada com sucesso.")

    url_base = "https://scon.stj.jus.br"
    url_pesquisa = f"{url_base}/SCON/pesquisar.jsp"

    payload = {
        'b': 'ACOR',
        'livre': termo,
        'O': 'JT',
        'operador': 'e',
        'thesaurus': 'JURIDICO'
    }

    print(f"Iniciando a busca por: '{termo}'...")

    try:
        sessao = requests.Session()
        response = sessao.post(url_pesquisa, data=payload)
        response.raise_for_status()

        soup = BeautifulSoup(response.content, 'html.parser')
        resultados = soup.find_all('div', class_='documento')

        if not resultados:
            print("Nenhum resultado encontrado para o termo pesquisado.")
            return

        print(f"Encontrados {len(resultados)} resultados. Iniciando downloads...")
        print("Aguarde, isso pode levar algum tempo...")

        count = 0
        for resultado in resultados:
            link_inteiro_teor = resultado.find('a', title="Exibir o inteiro teor do acórdão.")
            if not link_inteiro_teor:
                continue
            href_attr = link_inteiro_teor.get('href')
            match = re.search(r"inteiro_teor\('([^']+)'\)", href_attr)
            if match:
                url_pdf = url_base + match.group(1)
                print(f"PDF URL: {url_pdf}")

                # Defina nome_arquivo e num_registro conforme necessário
                nome_arquivo = f"{pasta}/arquivo_{count}.pdf"
                num_registro = f"{count}"

                if os.path.exists(nome_arquivo):
                    print(f"    -> Arquivo já existe. Pulando.")
                    continue

                try:
                    pdf_response = sessao.get(url_pdf)
                    pdf_response.raise_for_status()
                    with open(nome_arquivo, 'wb') as f:
                        f.write(pdf_response.content)
                    print(f"    -> Download concluído: {nome_arquivo}")
                    sleep(500)
                except requests.exceptions.RequestException as e:
                    print(f"    -> Erro ao baixar o PDF do registro {num_registro}: {e}")
                count += 1

    except requests.exceptions.RequestException as e:
        print(f"Ocorreu um erro na requisição principal: {e}")


def baixar_jurisprudencia_tjba(termo, pasta):
    """
    Função refeita com Selenium para navegar e converter as páginas HTML para PDF.
    """
    if not os.path.exists(pasta):
        os.makedirs(pasta)
        print(f"Pasta '{pasta}' criada com sucesso.")

    # Configura as opções do Firefox
    firefox_options = FirefoxOptions()
    # Descomente a linha abaixo para rodar em modo "invisível"
    # firefox_options.add_argument("--headless")

    # Inicializa o driver do Firefox
    driver = webdriver.Firefox(service=FirefoxService(GeckoDriverManager().install()), options=firefox_options)

    print(f"\n--- INICIANDO BUSCA NO TJBA (SELENIUM/FIREFOX) ---")

    try:
        url = "https://jurisprudencia.tjba.jus.br/"
        print(f"Acessando: {url}")
        driver.get(url)

        wait = WebDriverWait(driver, 20)

        # Encontra o campo de busca, digita o termo e clica no botão de pesquisa
        search_input = wait.until(EC.presence_of_element_located((By.NAME, "assunto")))
        print(f"Pesquisando por: '{termo}'...")
        search_input.send_keys(termo)

        search_button = driver.find_element(By.CSS_SELECTOR, "button.btn-custom-action")
        search_button.click()

        # Espera os resultados aparecerem
        print("Aguardando resultados...")
        wait.until(EC.presence_of_element_located((By.CLASS_NAME, "result-cards")))
        time.sleep(3)  # Pausa extra para garantir a renderização

        # Encontra os links de "Inteiro Teor"
        links_inteiro_teor = driver.find_elements(By.XPATH, "//a[contains(text(), 'Inteiro Teor')]")

        if not links_inteiro_teor:
            print("Nenhum link 'Inteiro Teor' encontrado.")
            return

        print(f"Encontrados {len(links_inteiro_teor)} resultados. Convertendo os 10 primeiros para PDF...")

        # 1. Coleta as URLs para visitar
        urls_para_converter = []
        for link in links_inteiro_teor[:10]:
            urls_para_converter.append(link.get_attribute('href'))

        # 2. Loop para visitar cada URL e converter para PDF
        for i, url_html in enumerate(urls_para_converter):
            try:
                # Extrai um identificador único da URL para o nome do arquivo
                identificador = url_html.split('/')[-1]
                nome_arquivo = f"tjba_{identificador}.pdf"
                caminho_arquivo = os.path.join(pasta, nome_arquivo)

                if os.path.exists(caminho_arquivo):
                    print(f"  -> Arquivo {i + 1} já existe. Pulando.")
                    continue

                print(f"  -> Abrindo página {i + 1} para converter: {url_html}")
                # Navega até a página do "Inteiro Teor"
                driver.get(url_html)
                # Dê um tempo para a página carregar completamente
                time.sleep(4)

                # Usa a função de impressão do Selenium para obter o PDF em base64
                pdf_base64 = driver.print_page()

                # Decodifica o base64 e salva como um arquivo PDF binário
                pdf_data = base64.b64decode(pdf_base64)
                with open(caminho_arquivo, 'wb') as f:
                    f.write(pdf_data)
                print(f"    -> PDF salvo com sucesso: {nome_arquivo}")

            except Exception as e:
                print(f"    -> Erro ao converter para PDF a página {i + 1}: {e}")

        print("\nConversão para PDF finalizada.")

    except Exception as e:
        print(f"Ocorreu um erro durante a execução do Selenium: {e}")

    finally:
        # Garante que o navegador será fechado mesmo se ocorrer um erro
        if 'driver' in locals() and driver.service.is_connectable():
            print("Fechando o navegador.")
            driver.quit()


# def montar_url_pesquisa_stf(termo, page=1, page_size=10):
#     base_url = "https://jurisprudencia.stf.jus.br/pages/search"
#     # A query string para o STF não precisa de codificação manual com requests.utils.quote
#     # A biblioteca requests faz isso automaticamente quando usamos o parâmetro 'params'
#     url = (
#         f"{base_url}?base=acordaos&pesquisa_inteiro_teor=false&sinonimo=true&plural=true"
#         f"&radicais=false&buscaExata=true&page={page}&pageSize={page_size}"
#         f"&queryString={termo}&sort=_score&sortBy=desc"
#     )
#     return url
#
#
# def baixar_jurisprudencia_stf(termo, pasta):
#     if not os.path.exists(pasta):
#         os.makedirs(pasta)
#         print(f"Pasta '{pasta}' criada com sucesso.")
#
#     url_pesquisa = montar_url_pesquisa_stf(termo)
#     print(f"\nIniciando a busca por: '{termo}' no STF...")
#     print(f"URL de busca: {url_pesquisa}")
#
#     try:
#
#         sessao = requests.Session()
#         # NOTA: O site do STJ raramente apresenta o problema de SSL,
#         # mas adicionamos 'verify=False' por consistência.
#         response = sessao.post(url_pesquisa, data=payload, verify=False)
#         response.raise_for_status()
#
#         soup = BeautifulSoup(response.content, 'html.parser')
#         # <-- 3. CORREÇÃO CRÍTICA: A classe correta dos resultados é 'result-item-container'
#         resultados = soup.find_all('div', class_='result-item-container')
#
#         if not resultados:
#             print("Nenhum resultado encontrado para o termo pesquisado no STF.")
#             return
#
#         print(f"Encontrados {len(resultados)} resultados no STF. Iniciando downloads...")
#
#         count = 0
#         for resultado in resultados:
#             # O link para o inteiro teor está dentro de uma div com a classe 'result-item-options'
#             opcoes = resultado.find('div', class_='result-item-options')
#             if not opcoes:
#                 continue
#
#             link_inteiro_teor = opcoes.find('a', text=re.compile(r"\s*Inteiro Teor\s*", re.IGNORECASE))
#             if not link_inteiro_teor:
#                 continue
#
#             href_attr = link_inteiro_teor.get('href')
#             # O href já é o caminho para o download do PDF
#             url_pdf = "https://jurisprudencia.stf.jus.br" + href_attr
#             print(f"  - Encontrado PDF: {url_pdf}")
#
#             # Extrai um identificador do link para usar como nome do arquivo
#             identificador = href_attr.split('/')[-1].split('?')[0]
#             nome_arquivo = f"{pasta}/stf_{identificador}.pdf"
#
#             if os.path.exists(nome_arquivo):
#                 print(f"    -> Arquivo já existe. Pulando.")
#                 continue
#
#             try:
#                 # <-- 2. Use o certifi aqui também para o download
#                 pdf_response = sessao.get(url_pdf, verify=certifi.where())
#                 pdf_response.raise_for_status()
#
#                 with open(nome_arquivo, 'wb') as f:
#                     f.write(pdf_response.content)
#                 print(f"    -> Download concluído: {nome_arquivo}")
#
#             except requests.exceptions.RequestException as e:
#                 print(f"    -> Erro ao baixar o PDF {identificador}: {e}")
#             count += 1
#
#     except requests.exceptions.RequestException as e:
#         print(f"Ocorreu um erro na requisição principal do STF: {e}")


if __name__ == "__main__":
    print("\n" + "=" * 60)
    print("🚀 INICIANDO WEB SCRAPER DE JURISPRUDÊNCIAS")
    print("=" * 60)
    print(f"Termo de busca: '{termo_pesquisa}'")
    print(f"Destino: {pasta_downloads_raw}")
    print("=" * 60 + "\n")

    # Baixa jurisprudências do TJBA (Selenium)
    print("\n📥 BAIXANDO DO TJBA...")
    baixar_jurisprudencia_tjba(termo_pesquisa, pasta_downloads_raw)

    # Baixa jurisprudências do STJ (requests)
    print("\n📥 BAIXANDO DO STJ...")
    baixar_jurisprudencia_stj(termo_pesquisa, pasta_downloads_raw)

    print("\n" + "=" * 60)
    print("✅ SCRAPER FINALIZADO!")
    print("=" * 60)
    print(f"📁 Verifique os PDFs em: {pasta_downloads_raw}")
    print("\n💡 Próximos passos:")
    print("   1. Processar PDFs: curl -X POST http://localhost:8080/api/pdf/extract-all")
    print("   2. Indexar: curl -X POST http://localhost:8080/api/validation/start-indexing")
    print("=" * 60 + "\n")
