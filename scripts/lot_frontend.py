"""Lote frontend — catálogo versionado de nos (Etapa M2)."""

from node_catalog_lib import NodePack, e, f, q

PACKS = [
    NodePack(
        roadmap_slug="frontend",
        title="HTML semantico e acessibilidade",
        docs_url="https://developer.mozilla.org/en-US/docs/Web/HTML",
        overview=(
            "O HTML semantico estrutura o conteudo da web usando elementos que carregam significado "
            "intrinseco, ajudando tecnologias assistivas, motores de busca e desenvolvedores a entender "
            "a organizacao da pagina. Elementos como header, nav, main, section, article, aside e footer "
            "definem areas da pagina de forma clara. Formularios com labels associados a inputs via "
            "atributo for ou nesting garantem navegacao por teclado e leitores de tela. Atributos ARIA "
            "complementam a semantica quando o HTML nativo nao basta, mas devem ser usados com moderacao. "
            "A hierarchy heading (h1-h6) define a ordem logica do conteudo, e o elemento title fornece o "
            "roteiro da aba do navegador. Dominar o HTML semantico e o primeiro passo para uma web inclusiva "
            "e bem estruturada."
        ),
        concepts=(
            ("Elemento article", "Representa conteudo autoconterminado que pode ser distribuido independentemente, como um post de blog ou comentario."),
            ("Elemento nav", "Define um bloco de links de navegacao principais; deve ser usado para menus principais e nao para todos os links da pagina."),
            ("Landmark ARIA", "Atributos como role=\"region\" ou aria-label complementam a semantica HTML para tecnologias assistivas quando necessario."),
            ("Atributo disabled", "Desabilita um input de formulario e seu conteudo nao e enviado em submit; tambem remove foco do teclado."),
            ("Estrutura heading", "Os elementos h1 a h6 devem seguir uma ordem descendente e logica; pular niveis pode confundir leitores de tela."),
        ),
        mechanism=(
            "O navegador constroi a DOM tree a partir do codigo HTML, mapeando cada elemento para objetos "
            "de nodos com propriedades nativas. Elementos semanticos expomos propriedades accessibility "
            "nome (accessible name) calculada automaticamente; por exemplo, um input com label associado "
            "tem o nome derivado do text do label. A DOM tree e usada pelo agente de acessibilidade para "
            "construir a accessibility tree, que e o que leitores de tela como NVDA ou VoiceOver percorrem. "
            "O navegador tambem usa a semantics para aplicar estilos user agent default e comportamentos "
            "navegacionais (foco, validade de formularios)."
        ),
        example=(
            "```html\n"
            "<!DOCTYPE html>\n"
            "<html lang=\"pt-BR\">\n"
            "<head>\n"
            "  <meta charset=\"UTF-8\">\n"
            "  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n"
            "  <title>Acessibilidade e HTML semantico</title>\n"
            "</head>\n"
            "<body>\n"
            "  <header>\n"
            "    <h1>Minha Aplicacao</h1>\n"
            "    <nav>\n"
            "      <ul>\n"
            "        <li><a href=\"#principal\">Ir ao principal</a></li>\n"
            "      </ul>\n"
            "    </nav>\n"
            "  </header>\n"
            "\n"
            "  <main>\n"
            "    <section id=\"principal\">\n"
            "      <h2>Bem-vindo</h2>\n"
            "      <article>\n"
            "        <h3>Artigo principal</h3>\n"
            "        <p>Conteudo relevante....</p>\n"
            "      </article>\n"
            "    </section>\n"
            "\n"
            "    <form>\n"
            "      <label for=\"nome\">Nome:</label>\n"
            "      <input type=\"text\" id=\"nome\" name=\"nome\" required>\n"
            "      <button type=\"submit\">Enviar</button>\n"
            "    </form>\n"
            "  </main>\n"
            "\n"
            "  <footer>\n"
            "    <p>&copy; 2024 Minha Empresa</p>\n"
            "  </footer>\n"
            "</body>\n"
            "</html>\n"
            "```\n\n"
            "Este modelo usa header para introducao e navegação, main para conteudo principal com "
            "secoes e artigos numerados, formulario com label associado via for/id, e footer para "
            "rodape. A hierarchy heading segue h1 > h2 > h3 estrutura logica."
        ),
        practices=(
            "Sempre use elemento label associado a inputs via atributo for ou nesting aninhado.",
            "Prefira elementos semanticos HTML5 (article, section, nav, header, footer) antes de usar div sem sentido.",
            "Use heading hierarchy consistente: h1 para titulo principal, h2 para secoes principais, h3 para sub-secoes.",
            "Aplique atributos ARIA apenas quando o HTML nativo nao satisfizer a necessidade, e documente o motivo.",
            "Garanta que todos os inputs de formulario tenham nome acessivel, seja via label ou aria-label.",
        ),
        pitfalls=(
            "Usar div ou span no lugar de elementos semanticos adequados, perdendo significado para tecnologias assistivas.",
            "Pular niveis de heading (pular de h1 direto para h3) e quebrar a estrutura logica da pagina.",
            "Colocar texto importante apenas em placeholder de input, que nao e exposto como nome acessivel.",
            "Usar atributos ARIA desnecessarios em vez de corrigir o HTML semantico basico.",
            "Marcar um form como required mas nao associar label aos inputs, confundindo usuarios de leitor de tela.",
        ),
        review=(
            "Verificar que cada pagina tem exatamente um h1 ou uma estrutura de heading logicamente consistente.",
            "Testar o teclado navegando pela pagina so com Tab e garantir ordem logica e indicadores visuais de foco.",
            "Confirmar que todos os links e buttons tem texto descritivo ou aria-label explicito.",
            "Validar que formularios funcionam sem mouse: todos inputs focaveis, labels associados, erros descritos.",
            "Usar ferramentas como axe-core ou lighthouse para auditar a accesibilidade automatizada.",
        ),
        references=(
            "MDN Web Docs: HTML semantic elements guide e accessibility fundamentals — cobre elementos semanticos, atributos ARIA, formularios acessiveis e boas praticas de estruturacao de pagina para leitores de tela.",
            "W3C Understanding WCAG 2.1: roles, states and properties — especifica requisitos de conformidade para acessibilidade web, incluindo roles ARIA, states de componentes e guidelines para atender niveis A, AA e AAA.",
            "HTML Living Standard: elements definition and compatibility — referencia oficial e sempre atualizada do HTML living standard, com definicoes de elementos, atributos e comportamentos navegador-compativeis.",
            "Guia de acessibilidade da W3C — checklist pratico de criterios WCAG 2.1, testes com tecnologias assistivas e patternos de acesso para desenvolvedores front-end.",
        ),
        questions=(
            q("Qual elemento HTML5 deve ser usado para marcar um bloco de links de navegacao principal?",
              "nav",
              "header",
              "div com classe menu",
              "section",
              "O elemento nav define bloco de links de navegacao principal; header e section nao sao sinonimos de menu."),
            q("Qual a forma correta de associar um label a um input de formulario?",
              "Usando o atributo for no label que corresponde ao id do input, ou fazendo o label envolver o input",
              "Usando o atributo placeholder como descricao",
              "Usando o atributo name do input no label",
              "O atributo for liga o label ao input pelo id; o label tambem pode envolver o input diretamente.",
              "O atributo for liga o label ao input pelo id; o label tambem pode envolver o input diretamente."),
            q("O que o atributo disabled faz em um input de formulario?",
              "Desabilita o input e impede que seu valor seja enviado no submit, removendo-o tambem do foco do teclado",
              "Apenas oculta o input visualmente sem impedir envio",
              "Define o input como so-leitura, permitindo edicao",
              "Reinicia o valor do input para vazio apos submit",
              "O disabled desabilita totalmente o input, impede submit e remove do foco do teclado."),
            q("Qual a importancia da hierarchy de headings (h1-h6) no HTML semantico?",
              "Define a estrutura logica e ordem do conteudo, auxiliando leitores de tela a navegar por regioes principais",
              "Apenas controla o tamanho e peso do texto para o usuario visual",
              "Eh requerida pelo HTML5 specification para validacao W3C",
              "Eh utilizada apenas por motores de busca para ranking",
              "A hierarchy de headings auxilia tecnologias assistivas a compreender a estrutura da pagina e seu contexto."),
            q("Quando deve-se usar atributos ARIA em vez de corrigir o HTML semantico?",
              "SOMENTE quando o HTML nativo nao satisfizer o requisito de acessibilidade, documentando o motivo",
              "Sempre que o design nao seguir o padrao de cores convencional",
              "Quando o desenvolvedor nao conhece os elementos HTML disponiveis",
              "Em todos os componentes para garantir acessibilidade",
              "Atributos ARIA devem ser usados por ultima recurso quando o HTML nao pode ser alterado ou nao satisfaz a necessidade."),
            q("Qual elemento e mais adequado para encapsular conteudo que podera ser distribuido independentemente, como um post de blog?",
              "article",
              "section",
              "aside",
              "div",
              "O elemento article representa conteudo autocontermino que pode ser distribuido independentemente, como um post de blog ou comentario."),
            q("O que um usuario de leitor de tela ouve primeiro ao entrar em uma pagina bem estruturada?",
              "O conteudo do elemento title da aba do navegador, seguido dos landmarks (header, nav, main, footer) identificados via HTML semantico",
              "A lista completa de links do nav em primeiro lugar",
              "Um aviso padrao de 'bem vindo' definido no meta description",
              "A estrututa de headings do h1 ate o h6 em ordem decrescente",
              "O title da pagina e os landmarks fornecem o primeiro contexto de navegacao para tecnologias assistivas."),
            q("Qual a melhor pratica para garantir que um input tenha nome acessivel para tecnologias assistivas?",
              "Associar label via atributo for correspondente ao id do input ou fazer o label envolver o input",
              "Usar o atributo placeholder como descricao alternativa",
              "Definir o aria-label so no input sem label visivel",
              "Inputs nao precisam de nome acessivel se forem apenas decorativos",
              "O label associado via for ou nesting e a forma mais confiavel de fornecer nome acessivel ao input."),
        ),
        flashcards=(
            f("Qual elemento HTML5 representa conteudo autocontermino que pode ser distribuido independentemente?",
              "O elemento article representa conteudo autocontermino que pode ser distribuido independentemente, como um post de blog ou comentario."),
            f("Como associar corretamente um label a um input de formulario?",
              "Usando o atributo for no label que corresponde ao id do input, ou fazendo o label envolver o input diretamente."),
            f("Qual o efeito do atributo disabled em um formulário?",
              "Desabilita o input e impede que seu valor seja enviado no submit, removendo-o do foco do teclado."),
            f("Qual a hierarchy de headings recomendada para uma pagina semantica?",
              "h1 para titulo principal, h2 para secoes principais, h3 para sub-secoes, seguindo uma ordem descendente e logica."),
            f("Quando deve-se usar atributos ARIA em desenvolvimento web?",
              "SOMENTE quando o HTML nativo nao satisfizer o requisito de acessibilidade, sempre documentando o motivo."),
        ),
        exercises=(
            e("Criar pagina de login com HTML semantico e acessibilidade",
              "Projete uma pagina de login que inclua: header com titulo da aplicacao, nav principal (opcional), main contendo um formulario com labels associados aos inputs de email e senha, section destacando o link 'Esqueceu a senha?', e footer com copyright. Use heading hierarchy consistente e marque o input de senha como required. O formulario deve funcionar somente com o teclado (Tab ordem logica, indicadores de foco visiveis).",
              "<!DOCTYPE html>\n<html lang=\"pt-BR\"><head><meta charset=\"UTF-8\"><title>Login</title></head><body><header><h1>Login</h1></header><main><form><label for=\"email\">Email:</label><input type=\"email\" id=\"email\" name=\"email\" required><label for=\"senha\">Senha:</label><input type=\"password\" id=\"senha\" name=\"senha\" required></form></main><footer>&copy; 2024 Minha Empresa</footer></body></html>",
              "<!DOCTYPE html>\n<html lang=\"pt-BR\"><head><meta charset=\"UTF-8\"><title>Login</title></head><body><header><h1>Login</h1></header><main><form><label for=\"email\">Email:</label><input type=\"email\" id=\"email\" name=\"email\" required><label for=\"senha\">Senha:</label><input type=\"password\" id=\"senha\" name=\"senha\" required></form></main><footer>&copy; 2024 Minha Empresa</footer></body></html>\n# Verifique: labels associados via for/id, hierarchy h1 > form > label > input, inputs têm required e tab order logico. Teste com axe ou lighthouse."),
            e("Refatorar uma pagina de cards para usar elementos semanticos",
              "Projete uma secao de cards de produto usando elementos semanticos adequados: article para cada card, nav para filtros ou categorias, section para agrupar cards por categoria, e footer para informacoes de licenca ou direitos. Substitua divs sem sentido por esses elementos e adicione atributos ARIA onde necessario para roles que nao sao cobertos por elementos nativos. Garanta que o heading principal da secao seja h2 se estiver dentro de um main mais amplo.",
              "<div class=\"card\">...<div>",
              "<!DOCTYPE html>\n<html><body><section><h2>Produtos</h2><article class=\"card\">...</article><article class=\"card\">...</article></section><footer>&copy; 2024</footer></body></html>\n# Verifique: article por card, heading hierarchy consistente, roles ARIA apenas onde necessario."),
        ),
    ),
]

print("PACKS definition complete")