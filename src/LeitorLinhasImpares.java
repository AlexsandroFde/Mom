import jakarta.jms.*;
import org.apache.activemq.ActiveMQConnection;
import org.apache.activemq.ActiveMQConnectionFactory;
import java.io.BufferedReader;
import java.io.FileReader;

public class LeitorLinhasImpares {
    private static String url = ActiveMQConnection.DEFAULT_BROKER_URL;
    private static String queueName = "FILA_LINHAS";
    private String filePath;

    public LeitorLinhasImpares(String filePath) {
        this.filePath = filePath;
    }

    public void processar() throws Exception {
        System.out.println("[LEITOR IMPARES] Iniciando...");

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

        // Lendo arquivo e enviando linhas ímpares
        BufferedReader reader = new BufferedReader(new FileReader(filePath));
        String line;
        int lineNumber = 0;
        int sentLines = 0;

        while ((line = reader.readLine()) != null) {
            lineNumber++;

            // Processar apenas linhas ímpares (1, 3, 5, ...)
            if (lineNumber % 2 == 1) {
                TextMessage message = session.createTextMessage(line);
                message.setIntProperty("lineNumber", lineNumber);
                producer.send(message);
                sentLines++;

                if (sentLines % 10 == 0) {
                    System.out.println("[LEITOR IMPARES] Enviadas " + sentLines + " linhas impares");
                }
            }
        }

        reader.close();

        System.out.println("[LEITOR IMPARES] Finalizado. Total de linhas impares enviadas: " + sentLines);

        producer.close();
        session.close();
        connection.close();
    }

    public static void main(String[] args) {
        if (args.length < 1) {
            System.out.println("Uso: java LeitorLinhasImpares <caminho_do_arquivo>");
            return;
        }

        try {
            LeitorLinhasImpares leitor = new LeitorLinhasImpares(args[0]);
            leitor.processar();
        } catch (Exception e) {
            System.err.println("Erro no Leitor de Linhas Impares: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
