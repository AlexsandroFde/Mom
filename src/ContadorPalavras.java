import jakarta.jms.*;
import org.apache.activemq.ActiveMQConnection;
import org.apache.activemq.ActiveMQConnectionFactory;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.File;
import java.util.*;

public class ContadorPalavras implements MessageListener {
    private static String url = ActiveMQConnection.DEFAULT_BROKER_URL;
    private static String queueName = "FILA_LINHAS";
    private static String topicName = "TOPICO_PALAVRAS";

    private List<String> keywords;
    private Map<String, Integer> wordCounts;
    private Session session;
    private MessageProducer publisher;
    private int processedLines = 0;
    private String instanceId;
    private long lastKeywordsModified = 0;
    private static final String KEYWORDS_FILE = "data/keywords.txt";

    public ContadorPalavras(String instanceId) {
        this.instanceId = instanceId;
        this.keywords = new ArrayList<>();
        this.wordCounts = new HashMap<>();
        loadKeywords();

        // Inicializar contadores
        for (String keyword : keywords) {
            wordCounts.put(keyword, 0);
        }
    }

    private void loadKeywords() {
        try {
            File keywordsFile = new File(KEYWORDS_FILE);
            lastKeywordsModified = keywordsFile.lastModified();
            
            BufferedReader reader = new BufferedReader(new FileReader(keywordsFile));
            String line;
            keywords.clear();
            List<String> tempKeywords = new ArrayList<>();
            
            while ((line = reader.readLine()) != null) {
                String keyword = line.trim().toLowerCase();
                if (!keyword.isEmpty()) {
                    tempKeywords.add(keyword);
                }
            }
            reader.close();
            
            // Ordenar palavras por tamanho (maior primeiro) para evitar interferência
            // Ex: "paralela" deve ser processada antes de "para"
            tempKeywords.sort((a, b) -> Integer.compare(b.length(), a.length()));
            keywords.addAll(tempKeywords);
            
            System.out.println("[CONTADOR " + instanceId + "] Palavras-chave carregadas (ordenadas): " + keywords);
        } catch (Exception e) {
            System.err.println("[CONTADOR " + instanceId + "] Erro ao carregar palavras-chave: " + e.getMessage());
            // Palavras padrão caso não encontre o arquivo
            keywords.clear();
            keywords.add("computação");
            keywords.add("paralela");
            keywords.add("sistema");
        }
    }
    
    private void checkAndReloadKeywords() {
        try {
            File keywordsFile = new File(KEYWORDS_FILE);
            long currentModified = keywordsFile.lastModified();
            
            if (currentModified > lastKeywordsModified) {
                System.out.println("[CONTADOR " + instanceId + "] Arquivo de keywords modificado! Recarregando...");
                loadKeywords();
                
                // Resetar contadores
                wordCounts.clear();
                for (String keyword : keywords) {
                    wordCounts.put(keyword, 0);
                }
                processedLines = 0;
                
                System.out.println("[CONTADOR " + instanceId + "] Contadores resetados para nova busca");
            }
        } catch (Exception e) {
            System.err.println("[CONTADOR " + instanceId + "] Erro ao verificar keywords: " + e.getMessage());
        }
    }

    public void iniciar() {
        try {
            System.out.println("[CONTADOR " + instanceId + "] Iniciando...");

            // Estabelecendo conexão com o Servidor JMS
            ConnectionFactory connectionFactory = new ActiveMQConnectionFactory(url);
            Connection connection = connectionFactory.createConnection();
            connection.start();

            // Criando Session
            session = connection.createSession(false, Session.AUTO_ACKNOWLEDGE);

            // Criando Queue para consumir
            Destination queueDestination = session.createQueue(queueName);

            // Criando Topic para publicar
            Destination topicDestination = session.createTopic(topicName);

            // Criando Consumidor da fila
            MessageConsumer consumer = session.createConsumer(queueDestination);
            consumer.setMessageListener(this);

            // Criando Publisher para o tópico
            publisher = session.createProducer(topicDestination);

            System.out.println("[CONTADOR " + instanceId + "] Aguardando mensagens da fila...");

            // Manter o programa rodando
            Thread.sleep(Long.MAX_VALUE);

        } catch (Exception e) {
            System.err.println("[CONTADOR " + instanceId + "] Erro: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @Override
    public void onMessage(Message message) {
        try {
            // Verificar se keywords foram modificadas antes de processar
            checkAndReloadKeywords();
            
            if (message instanceof TextMessage) {
                TextMessage textMessage = (TextMessage) message;
                String line = textMessage.getText();
                int lineNumber = textMessage.getIntProperty("lineNumber");

                processedLines++;

                // Converter linha para minúsculas para comparação case-insensitive
                String lowerLine = line.toLowerCase();

                // Contar ocorrências de cada palavra-chave na linha
                Map<String, Integer> lineCount = new HashMap<>();
                for (String keyword : keywords) {
                    int count = countOccurrences(lowerLine, keyword);
                    if (count > 0) {
                        wordCounts.put(keyword, wordCounts.get(keyword) + count);
                        lineCount.put(keyword, count);
                    }
                }

                // Se encontrou palavras-chave, publicar no tópico
                if (!lineCount.isEmpty()) {
                    publicarResultado(lineNumber, lineCount);
                }

                if (processedLines % 10 == 0) {
                    System.out.println("[CONTADOR " + instanceId + "] Linhas processadas: " + processedLines);
                    System.out.println("[CONTADOR " + instanceId + "] Contagens atuais: " + wordCounts);
                }
            }
        } catch (Exception e) {
            System.err.println("[CONTADOR " + instanceId + "] Erro ao processar mensagem: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private int countOccurrences(String text, String keyword) {
        int count = 0;
        int index = 0;

        while ((index = text.indexOf(keyword, index)) != -1) {
            // Verificar se é uma palavra completa (não parte de outra palavra)
            boolean isWordBoundaryBefore = (index == 0) || !Character.isLetterOrDigit(text.charAt(index - 1));
            boolean isWordBoundaryAfter = (index + keyword.length() >= text.length()) ||
                    !Character.isLetterOrDigit(text.charAt(index + keyword.length()));

            if (isWordBoundaryBefore && isWordBoundaryAfter) {
                count++;
                index += keyword.length(); // Avançar todo o comprimento da palavra encontrada
            } else {
                index++; // Avançar apenas 1 posição se não for palavra completa
            }
        }

        return count;
    }

    private void publicarResultado(int lineNumber, Map<String, Integer> lineCount) throws JMSException {
        // Criar mensagem JSON-like com os resultados
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        sb.append("\"instance\":\"").append(instanceId).append("\",");
        sb.append("\"line\":").append(lineNumber).append(",");
        sb.append("\"counts\":{");

        boolean first = true;
        for (Map.Entry<String, Integer> entry : lineCount.entrySet()) {
            if (!first)
                sb.append(",");
            sb.append("\"").append(entry.getKey()).append("\":").append(entry.getValue());
            first = false;
        }

        sb.append("},");
        sb.append("\"total\":{");

        first = true;
        for (Map.Entry<String, Integer> entry : wordCounts.entrySet()) {
            if (!first)
                sb.append(",");
            sb.append("\"").append(entry.getKey()).append("\":").append(entry.getValue());
            first = false;
        }

        sb.append("}}");

        TextMessage message = session.createTextMessage(sb.toString());
        publisher.send(message);
    }

    // Método de teste para verificar a lógica de contagem
    private static void testarContagem() {
        System.out.println("\n=== TESTE DE CONTAGEM DE PALAVRAS ===");
        ContadorPalavras teste = new ContadorPalavras("TESTE");
        
        // Teste 1: Palavras que podem interferir
        teste.keywords.clear();
        teste.keywords.add("paralela");
        teste.keywords.add("para");
        
        String texto1 = "Este sistema é para computação paralela";
        System.out.println("Texto: \"" + texto1 + "\"");
        System.out.println("  'para' encontradas: " + teste.countOccurrences(texto1.toLowerCase(), "para"));
        System.out.println("  'paralela' encontradas: " + teste.countOccurrences(texto1.toLowerCase(), "paralela"));
        
        // Teste 2: Palavra repetida
        String texto2 = "para para para";
        System.out.println("\nTexto: \"" + texto2 + "\"");
        System.out.println("  'para' encontradas: " + teste.countOccurrences(texto2.toLowerCase(), "para"));
        
        // Teste 3: Palavra dentro de outra
        String texto3 = "aparato aparece para paralelo";
        System.out.println("\nTexto: \"" + texto3 + "\"");
        System.out.println("  'para' encontradas: " + teste.countOccurrences(texto3.toLowerCase(), "para"));
        
        System.out.println("=== FIM DO TESTE ===\n");
    }

    public static void main(String[] args) {
        // Executar teste se --test for passado
        if (args.length > 0 && "--test".equals(args[0])) {
            testarContagem();
            return;
        }
        
        String instanceId = (args.length > 0) ? args[0] : "1";
        ContadorPalavras contador = new ContadorPalavras(instanceId);
        contador.iniciar();
    }
}
