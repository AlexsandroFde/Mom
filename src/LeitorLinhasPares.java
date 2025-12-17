import jakarta.jms.*;
import org.apache.activemq.ActiveMQConnection;
import org.apache.activemq.ActiveMQConnectionFactory;
import java.io.BufferedReader;
import java.io.FileReader;

public class LeitorLinhasPares {
    private static String url = ActiveMQConnection.DEFAULT_BROKER_URL;
    private static String queueName = "FILA_LINHAS";
    private String filePath;

    public LeitorLinhasPares(String filePath) {
        this.filePath = filePath;
    }

    public void processar() throws Exception {
        System.out.println("[LEITOR PARES] Iniciando...");

        // Estabelecendo conexão com o Servidor JMS
        ConnectionFactory connectionFactory = new ActiveMQConnectionFactory(url);
        Connection connection = connectionFactory.createConnection();
        connection.start();

        // Criando Session
        Session session = connection.createSession(false, Session.AUTO_ACKNOWLEDGE);

        // Criando Queue
        Destination destination = session.createQueue(queueName);

        // Criando Produtor
        MessageProducer producer = session.createProducer(destination);

        // Lendo arquivo e enviando linhas pares
        BufferedReader reader = new BufferedReader(new FileReader(filePath));
        String line;
        int lineNumber = 0;
        int sentLines = 0;

        while ((line = reader.readLine()) != null) {
            lineNumber++;

            // Processar apenas linhas pares (2, 4, 6, ...)
            if (lineNumber % 2 == 0) {
                TextMessage message = session.createTextMessage(line);
                message.setIntProperty("lineNumber", lineNumber);
                producer.send(message);
                sentLines++;

                if (sentLines % 10 == 0) {
                    System.out.println("[LEITOR PARES] Enviadas " + sentLines + " linhas pares");
                }
            }
        }

        reader.close();

        System.out.println("[LEITOR PARES] Finalizado. Total de linhas pares enviadas: " + sentLines);

        producer.close();
        session.close();
        connection.close();
    }

    public static void main(String[] args) {
        if (args.length < 1) {
            System.out.println("Uso: java LeitorLinhasPares <caminho_do_arquivo>");
            return;
        }

        try {
            LeitorLinhasPares leitor = new LeitorLinhasPares(args[0]);
            leitor.processar();
        } catch (Exception e) {
            System.err.println("Erro no Leitor de Linhas Pares: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
