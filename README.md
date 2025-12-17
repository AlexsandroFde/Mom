# Sistema de Contagem de Palavras com MOM

Sistema de computação paralela para contagem de palavras-chave usando Message-Oriented Middleware (ActiveMQ).

## 🚀 Quick Start (3 comandos)

```bash
setup.bat    # Configurar ambiente
build.bat    # Compilar projeto
start.bat    # Iniciar tudo automaticamente
```

**Pronto!** O sistema inicia automaticamente todos os componentes.

## 📋 Comandos

| Comando | Função |
|---------|--------|
| `setup.bat` | Configura e baixa dependências |
| `build.bat` | Compila o projeto |
| `start.bat` | **Inicia Dashboard + 2 Contadores + Cliente** |

## 🎯 Como Usar

1. **Primeira vez:**
   ```bash
   setup.bat
   build.bat
   start.bat
   ```

2. **Depois:**
   ```bash
   start.bat
   ```

3. **Na janela Cliente:**
   - Digite: `computacao,paralela,sistema`
   - Selecione: `data\arquivo_teste.txt`
   - Clique: **Iniciar Processamento**

4. **Observe o Dashboard** atualizando em tempo real!

## 📊 Arquitetura

```
Cliente → Leitores → FILA → Contadores → TÓPICO → Dashboard
```

- **Paralelismo:** Múltiplos workers simultâneos
- **MOM:** ActiveMQ gerencia filas e tópicos
- **Real-time:** Dashboard atualiza instantaneamente

## 🔧 Pré-requisitos

- Java JDK 8+
- ✅ **ActiveMQ já incluído!** (apache-activemq-6.2.0/)

**O script `start.bat` inicia o ActiveMQ automaticamente se não estiver rodando!**

Console: http://localhost:8161/admin (admin/admin)

---
**Sistema de demonstração de MOM com ActiveMQ**
