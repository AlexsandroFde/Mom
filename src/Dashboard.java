import jakarta.jms.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import org.apache.activemq.ActiveMQConnection;
import org.apache.activemq.ActiveMQConnectionFactory;
import java.awt.*;
import java.util.*;

public class Dashboard extends JFrame implements MessageListener {
    private static String url = ActiveMQConnection.DEFAULT_BROKER_URL;
    private static String topicName = "TOPICO_PALAVRAS";

    private JTable tableWordCounts;
    private DefaultTableModel tableModel;
    private JTextArea txtLog;
    private JLabel lblStatus;
    private JLabel lblTotalLines;
    private JLabel lblLastUpdate;

    private Map<String, Integer> totalCounts;
    private Map<String, Map<String, Integer>> contadorTotals; // Totais de cada contador separadamente
    private int totalLinesProcessed = 0;
    private Set<String> processedLines; // Para evitar contar a mesma linha duas vezes

    public Dashboard() {
        totalCounts = new HashMap<>();
        contadorTotals = new HashMap<>();
        processedLines = new HashSet<>();

        setTitle("Dashboard - Contador de Palavras");
        setSize(800, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        initComponents();
        iniciarSubscricao();
    }

    private void initComponents() {
        setLayout(new BorderLayout(10, 10));

        // Panel superior com status
        JPanel topPanel = new JPanel(new GridLayout(3, 1, 5, 5));
        topPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        lblStatus = new JLabel("Status: Aguardando dados...");
        lblStatus.setFont(new Font("Arial", Font.BOLD, 14));
        lblStatus.setForeground(new Color(0, 100, 200));

        lblTotalLines = new JLabel("Total de linhas processadas: 0");
        lblTotalLines.setFont(new Font("Arial", Font.PLAIN, 12));

        lblLastUpdate = new JLabel("Última atualização: -");
        lblLastUpdate.setFont(new Font("Arial", Font.ITALIC, 11));

        topPanel.add(lblStatus);
        topPanel.add(lblTotalLines);
        topPanel.add(lblLastUpdate);

        add(topPanel, BorderLayout.NORTH);

        // Tabela de contagem de palavras
        JPanel tablePanel = new JPanel(new BorderLayout());
        tablePanel.setBorder(BorderFactory.createTitledBorder("Contagem de Palavras-Chave"));

        String[] columnNames = { "Palavra-Chave", "Contagem Total" };
        tableModel = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tableWordCounts = new JTable(tableModel);
        tableWordCounts.setFont(new Font("Arial", Font.PLAIN, 14));
        tableWordCounts.setRowHeight(25);
        tableWordCounts.getColumnModel().getColumn(0).setPreferredWidth(200);
        tableWordCounts.getColumnModel().getColumn(1).setPreferredWidth(150);

        JScrollPane tableScrollPane = new JScrollPane(tableWordCounts);
        tablePanel.add(tableScrollPane, BorderLayout.CENTER);

        add(tablePanel, BorderLayout.CENTER);

        // Log de eventos
        JPanel logPanel = new JPanel(new BorderLayout());
        logPanel.setBorder(BorderFactory.createTitledBorder("Log de Atualizações"));
        logPanel.setPreferredSize(new Dimension(800, 150));

        txtLog = new JTextArea();
        txtLog.setEditable(false);
        txtLog.setFont(new Font("Monospaced", Font.PLAIN, 11));
        JScrollPane logScrollPane = new JScrollPane(txtLog);
        logPanel.add(logScrollPane, BorderLayout.CENTER);

        add(logPanel, BorderLayout.SOUTH);
    }

    private void iniciarSubscricao() {
        new Thread(() -> {
            try {
                log("=== Dashboard Iniciado ===");
                log("Conectando ao broker JMS em " + url);

                // Estabelecendo conexão com o Servidor JMS
                ConnectionFactory connectionFactory = new ActiveMQConnectionFactory(url);
                Connection connection = connectionFactory.createConnection();
                connection.start();

                // Criando Session
                Session session = connection.createSession(false, Session.AUTO_ACKNOWLEDGE);

                // Criando Topic
                Destination dest = session.createTopic(topicName);

                // Criando Subscriber
                MessageConsumer subscriber = session.createConsumer(dest);
                subscriber.setMessageListener(this);

                log("Inscrito no tópico: " + topicName);
                updateStatus("Conectado - Aguardando mensagens");

            } catch (Exception e) {
                log("ERRO ao conectar ao broker: " + e.getMessage());
                updateStatus("Erro de conexão!");
                e.printStackTrace();
            }
        }).start();
    }

    @Override
    public void onMessage(Message message) {
        try {
            if (message instanceof TextMessage) {
                TextMessage textMessage = (TextMessage) message;
                String jsonData = textMessage.getText();

                // Parse do JSON simplificado
                Map<String, Object> data = parseSimpleJson(jsonData);

                if (data != null) {
                    String instance = (String) data.get("instance");
                    int lineNumber = (Integer) data.get("line");
                    @SuppressWarnings("unchecked")
                    Map<String, Integer> totalMap = (Map<String, Integer>) data.get("total");

                    // Verificar se é uma nova busca (totais resetados)
                    if (contadorTotals.containsKey(instance)) {
                        Map<String, Integer> previousTotal = contadorTotals.get(instance);
                        // Se os totais diminuíram, é uma nova busca
                        boolean isNewSearch = false;
                        for (Map.Entry<String, Integer> entry : totalMap.entrySet()) {
                            if (previousTotal.containsKey(entry.getKey()) && 
                                entry.getValue() < previousTotal.get(entry.getKey())) {
                                isNewSearch = true;
                                break;
                            }
                        }
                        
                        if (isNewSearch) {
                            log("=== Nova busca detectada! Resetando contadores ===");
                            contadorTotals.clear();
                            totalCounts.clear();
                            processedLines.clear();
                            totalLinesProcessed = 0;
                        }
                    }

                    // Atualizar totais deste contador específico
                    contadorTotals.put(instance, new HashMap<>(totalMap));
                    
                    // Recalcular totais globais somando todos os contadores
                    totalCounts.clear();
                    for (Map<String, Integer> contadorTotal : contadorTotals.values()) {
                        for (Map.Entry<String, Integer> entry : contadorTotal.entrySet()) {
                            totalCounts.merge(entry.getKey(), entry.getValue(), Integer::sum);
                        }
                    }
                    
                    // Contar linhas processadas únicas
                    String lineKey = instance + "-" + lineNumber;
                    if (!processedLines.contains(lineKey)) {
                        processedLines.add(lineKey);
                        totalLinesProcessed++;
                    }

                    // Atualizar interface
                    SwingUtilities.invokeLater(() -> {
                        updateTable();
                        updateStatus("Recebendo dados");
                        lblTotalLines.setText("Total de linhas processadas: " + totalLinesProcessed);
                        lblLastUpdate.setText("Última atualização: " + new Date().toString());
                    });

                    log("Linha " + lineNumber + " processada por Contador " + instance);
                }
            }
        } catch (Exception e) {
            log("ERRO ao processar mensagem: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private Map<String, Object> parseSimpleJson(String json) {
        try {
            Map<String, Object> result = new HashMap<>();

            // Extrair instance
            String instancePattern = "\"instance\":\"([^\"]+)\"";
            java.util.regex.Pattern p = java.util.regex.Pattern.compile(instancePattern);
            java.util.regex.Matcher m = p.matcher(json);
            if (m.find()) {
                result.put("instance", m.group(1));
            }

            // Extrair line
            String linePattern = "\"line\":(\\d+)";
            p = java.util.regex.Pattern.compile(linePattern);
            m = p.matcher(json);
            if (m.find()) {
                result.put("line", Integer.parseInt(m.group(1)));
            }

            // Extrair total
            String totalPattern = "\"total\":\\{([^}]+)\\}";
            p = java.util.regex.Pattern.compile(totalPattern);
            m = p.matcher(json);
            if (m.find()) {
                String totals = m.group(1);
                Map<String, Integer> totalMap = new HashMap<>();

                String[] pairs = totals.split(",");
                for (String pair : pairs) {
                    String[] keyValue = pair.split(":");
                    if (keyValue.length == 2) {
                        String key = keyValue[0].replaceAll("\"", "").trim();
                        int value = Integer.parseInt(keyValue[1].trim());
                        totalMap.put(key, value);
                    }
                }

                result.put("total", totalMap);
            }

            return result;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private void updateTable() {
        tableModel.setRowCount(0);

        // Ordenar por palavra-chave
        java.util.List<Map.Entry<String, Integer>> entries = new ArrayList<>(totalCounts.entrySet());
        entries.sort(Map.Entry.comparingByKey());

        for (Map.Entry<String, Integer> entry : entries) {
            tableModel.addRow(new Object[] { entry.getKey(), entry.getValue() });
        }
    }

    private void updateStatus(String status) {
        SwingUtilities.invokeLater(() -> {
            lblStatus.setText("Status: " + status);
        });
    }

    private void log(String message) {
        SwingUtilities.invokeLater(() -> {
            String timestamp = String.format("[%tT] ", new Date());
            txtLog.append(timestamp + message + "\n");
            txtLog.setCaretPosition(txtLog.getDocument().getLength());
        });
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Dashboard dashboard = new Dashboard();
            dashboard.setVisible(true);
        });
    }
}
