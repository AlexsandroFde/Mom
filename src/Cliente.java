import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class Cliente extends JFrame {
    private JTextField txtKeywords;
    private JTextField txtFilePath;
    private JButton btnSelectFile;
    private JButton btnStart;
    private JTextArea txtLog;
    private File selectedFile;

    public Cliente() {
        setTitle("Cliente - Contador de Palavras");
        setSize(600, 400);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        initComponents();
    }

    private void initComponents() {
        setLayout(new BorderLayout(10, 10));

        // Panel superior para inputs
        JPanel topPanel = new JPanel(new GridBagLayout());
        topPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(5, 5, 5, 5);

        // Keywords
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 0;
        topPanel.add(new JLabel("Palavras-chave (separadas por vírgula):"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1;
        txtKeywords = new JTextField();
        txtKeywords.setText("computação, paralela, sistema");
        topPanel.add(txtKeywords, gbc);

        // File selection
        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.weightx = 0;
        topPanel.add(new JLabel("Arquivo de entrada:"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1;
        JPanel filePanel = new JPanel(new BorderLayout(5, 5));
        txtFilePath = new JTextField();
        txtFilePath.setEditable(false);
        btnSelectFile = new JButton("Selecionar");
        btnSelectFile.addActionListener(e -> selectFile());
        filePanel.add(txtFilePath, BorderLayout.CENTER);
        filePanel.add(btnSelectFile, BorderLayout.EAST);
        topPanel.add(filePanel, gbc);

        // Start button
        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.gridwidth = 2;
        gbc.weightx = 0;
        gbc.fill = GridBagConstraints.NONE;
        gbc.anchor = GridBagConstraints.CENTER;
        btnStart = new JButton("Iniciar Processamento");
        btnStart.setFont(new Font("Arial", Font.BOLD, 14));
        btnStart.addActionListener(e -> startProcessing());
        topPanel.add(btnStart, gbc);

        add(topPanel, BorderLayout.NORTH);

        // Log area
        JPanel logPanel = new JPanel(new BorderLayout());
        logPanel.setBorder(BorderFactory.createTitledBorder("Log de Execução"));
        txtLog = new JTextArea();
        txtLog.setEditable(false);
        txtLog.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JScrollPane scrollPane = new JScrollPane(txtLog);
        logPanel.add(scrollPane, BorderLayout.CENTER);
        add(logPanel, BorderLayout.CENTER);
    }

    private void selectFile() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setCurrentDirectory(new File(System.getProperty("user.dir")));
        int result = fileChooser.showOpenDialog(this);

        if (result == JFileChooser.APPROVE_OPTION) {
            selectedFile = fileChooser.getSelectedFile();
            txtFilePath.setText(selectedFile.getAbsolutePath());
            log("Arquivo selecionado: " + selectedFile.getName());
        }
    }

    private void startProcessing() {
        if (selectedFile == null || !selectedFile.exists()) {
            JOptionPane.showMessageDialog(this,
                    "Por favor, selecione um arquivo válido!",
                    "Erro",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        String keywordsText = txtKeywords.getText().trim();
        if (keywordsText.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Por favor, insira pelo menos uma palavra-chave!",
                    "Erro",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Parse keywords
        String[] keywords = keywordsText.split("\\s*,\\s*");
        List<String> keywordList = new ArrayList<>();
        for (String keyword : keywords) {
            if (!keyword.isEmpty()) {
                keywordList.add(keyword.toLowerCase());
            }
        }

        btnStart.setEnabled(false);
        btnSelectFile.setEnabled(false);
        btnStart.setText("Processando...");

        log("=== Iniciando Processamento ===");
        log("Arquivo: " + selectedFile.getAbsolutePath());
        log("Palavras-chave: " + keywordList);
        log("Palavras-chave enviadas para compartilhamento global");

        // Salvar keywords em arquivo temporário para os contadores
        try {
            // Aguardar um pouco para garantir que timestamp seja diferente
            Thread.sleep(100);
            
            java.io.FileWriter fw = new java.io.FileWriter("data/keywords.txt");
            for (String kw : keywordList) {
                fw.write(kw + "\n");
            }
            fw.close();
            log("Arquivo de palavras-chave atualizado: keywords.txt");
            log("Os contadores detectarão a mudança e resetarão automaticamente");
            
            // Aguardar para garantir que os contadores detectem a mudança
            Thread.sleep(500);
        } catch (Exception e) {
            log("ERRO ao criar arquivo de palavras-chave: " + e.getMessage());
        }

        // Contador para controlar quando as threads terminam
        final int[] completedThreads = {0};
        final Object lock = new Object();

        // Iniciar threads dos leitores
        new Thread(() -> {
            try {
                log("\n--- Iniciando Leitor de Linhas Pares ---");
                LeitorLinhasPares leitorPares = new LeitorLinhasPares(selectedFile.getAbsolutePath());
                leitorPares.processar();
                log("Leitor de Linhas Pares finalizado");
            } catch (Exception e) {
                log("ERRO no Leitor de Linhas Pares: " + e.getMessage());
                e.printStackTrace();
            } finally {
                synchronized (lock) {
                    completedThreads[0]++;
                    if (completedThreads[0] == 2) {
                        finalizarProcessamento();
                    }
                }
            }
        }).start();

        new Thread(() -> {
            try {
                Thread.sleep(100); // Pequeno delay para evitar conflito
                log("\n--- Iniciando Leitor de Linhas Impares ---");
                LeitorLinhasImpares leitorImpares = new LeitorLinhasImpares(selectedFile.getAbsolutePath());
                leitorImpares.processar();
                log("Leitor de Linhas Impares finalizado");
            } catch (Exception e) {
                log("ERRO no Leitor de Linhas Impares: " + e.getMessage());
                e.printStackTrace();
            } finally {
                synchronized (lock) {
                    completedThreads[0]++;
                    if (completedThreads[0] == 2) {
                        finalizarProcessamento();
                    }
                }
            }
        }).start();

        log("\n*** Os leitores estao processando o arquivo em paralelo ***");
        log("*** Inicie os Contadores de Palavras e o Dashboard para ver os resultados ***");
    }

    private void finalizarProcessamento() {
        SwingUtilities.invokeLater(() -> {
            btnStart.setEnabled(true);
            btnSelectFile.setEnabled(true);
            btnStart.setText("Iniciar Processamento");
            log("\n=== Processamento Concluído ===");
            log("Você pode iniciar uma nova busca quando desejar!\n");
        });
    }

    private void log(String message) {
        SwingUtilities.invokeLater(() -> {
            txtLog.append(message + "\n");
            txtLog.setCaretPosition(txtLog.getDocument().getLength());
        });
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Cliente cliente = new Cliente();
            cliente.setVisible(true);
        });
    }
}
