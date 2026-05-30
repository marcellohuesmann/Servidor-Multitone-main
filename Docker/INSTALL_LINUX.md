# Guia de Instalação — Plataforma Multitone Server em Linux

## Visão Geral

Este guia cobre a instalação completa da Plataforma Multitone em um servidor Linux, desde a preparação do sistema operacional até o deploy da aplicação.

### O que será instalado

| Serviço | Tecnologia | Porta |
|---|---|---|
| Multitone Server | Tomcat 7 + Java 8 | 8080 |
| Banco de Dados | MySQL 5.7 | 3306 |
| Telefonia VoIP | FreeSWITCH 1.10 | 5060 (SIP), 8021 (ESL) |

> **Todos os serviços rodam em containers Docker.** Não é necessário instalar Java, Ant, GWT, MySQL ou FreeSWITCH diretamente no sistema operacional.

---

## 1. Sistema Operacional Recomendado

**Ubuntu Server 22.04 LTS** (ou 24.04 LTS)

- Suporte de longo prazo (5 anos de atualizações de segurança)
- Docker com suporte oficial de primeira classe
- Maior comunidade e documentação disponível
- Compatível com a imagem Docker base do projeto

### Requisitos mínimos de hardware

| Recurso | Mínimo | Recomendado |
|---|---|---|
| CPU | 2 cores | 4 cores |
| RAM | 2 GB | 4 GB |
| Disco | 20 GB | 50 GB |
| Rede | 1 interface | 1 interface |

---

## 2. Preparar o Ubuntu Server

Após instalar o Ubuntu Server, execute os comandos abaixo **uma única vez**:

### 2.1. Atualizar o sistema

```bash
sudo apt update && sudo apt upgrade -y
```

### 2.2. Instalar Docker e Docker Compose

```bash
sudo apt install -y docker.io docker-compose
```

### 2.3. Permitir uso do Docker sem sudo

```bash
sudo usermod -aG docker $USER
```

### 2.4. Reiniciar para aplicar permissões

```bash
sudo reboot
```

### 2.5. Verificar instalação

Após o reboot, confirme que o Docker está funcionando:

```bash
docker --version
docker-compose --version
```

---

## 3. Copiar o Projeto para o Servidor

Transfira a pasta `Servidor-Multitone-main` para o servidor Linux. Exemplo via SCP:

```bash
# A partir da máquina Windows (PowerShell):
scp -r "Servidor-Multitone-main" usuario@IP-DO-SERVIDOR:/home/usuario/
```

Ou via Git (se o projeto estiver em repositório):

```bash
# No servidor Linux:
git clone <URL-DO-REPOSITORIO> Servidor-Multitone-main
```

---

## 4. Configurar Variáveis de Ambiente

```bash
cd Servidor-Multitone-main/Docker
cp .env.example .env
nano .env
```

Ajuste os valores conforme seu ambiente:

```env
# ─── MySQL ──────────────────────────────────────────
MYSQL_ROOT_PASSWORD=SuaSenhaSegura123
MYSQL_USER=multitone_user
MYSQL_PWD=multitone
MYSQL_DB=multitone

# ─── FreeSWITCH ────────────────────────────────────
FS_SIP_PORT=5060
FS_ESL_PORT=8021

# ─── Multitone ─────────────────────────────────────
TOMCAT_PORT=8080
Xmx=512m
```

> **Importante:** Altere `MYSQL_ROOT_PASSWORD` para uma senha segura em produção.

---

## 5. Compilar e Subir

### 5.1. Compilar o código-fonte e montar os containers

```bash
docker-compose build
```

Este comando executa automaticamente:
1. Baixa JDK 8, Ant e GWT 2.7.0 (em container temporário)
2. Compila o código-fonte Java/GWT → gera `Multitone.war`
3. Monta o container final com Tomcat 7 + WAR
4. Prepara containers MySQL e FreeSWITCH

A primeira execução pode levar **5-15 minutos** (download de imagens + compilação GWT).
Builds subsequentes são mais rápidos devido ao cache do Docker.

### 5.2. Subir todos os serviços

```bash
docker-compose up -d
```

O Docker irá:
1. Iniciar o MySQL e criar o banco de dados (executa `multitone_install.sql` + `UPDATE.sql` na primeira vez)
2. Iniciar o FreeSWITCH
3. Aguardar o MySQL ficar saudável (healthcheck)
4. Iniciar o Multitone Server

### 5.3. Verificar se tudo subiu

```bash
docker-compose ps
```

Resultado esperado:

```
       Name                    State         Ports
─────────────────────────────────────────────────────
multitone-freeswitch   Up      5060/tcp, 5060/udp, 8021/tcp
multitone-mysql        Up      0.0.0.0:3306->3306/tcp
multitone-server       Up      0.0.0.0:8080->8080/tcp
```

---

## 6. Acessar a Plataforma

Abra o navegador e acesse:

```
http://IP-DO-SERVIDOR:8080
```

---

## 7. Comandos de Operação

### Dia a dia

| Comando | Função |
|---|---|
| `docker-compose up -d` | Subir todos os serviços |
| `docker-compose down` | Parar todos os serviços |
| `docker-compose restart` | Reiniciar sem recompilar |
| `docker-compose logs -f` | Acompanhar logs em tempo real |
| `docker-compose logs -f multitone` | Logs apenas do Multitone |
| `docker-compose ps` | Ver status dos serviços |

### Manutenção

| Comando | Função |
|---|---|
| `docker-compose build` | Recompilar após alterações no código |
| `docker-compose build --no-cache` | Recompilar do zero (ignora cache) |
| `docker exec -it multitone-server bash` | Terminal dentro do container Multitone |
| `docker exec -it multitone-mysql bash` | Terminal dentro do container MySQL |
| `docker exec -it multitone-mysql mysql -u root -p` | Acesso direto ao MySQL |

### Backup do banco de dados

```bash
# Exportar
docker exec multitone-mysql mysqldump -u root -pSuaSenha multitone > backup.sql

# Importar
docker exec -i multitone-mysql mysql -u root -pSuaSenha multitone < backup.sql
```

---

## 8. Configuração do multitone.properties

Na primeira execução, um `multitone.properties` básico é criado automaticamente no volume persistente. Para editá-lo:

```bash
# Localizar o volume
docker volume inspect multitone-config

# Editar (o path exato aparece no campo "Mountpoint")
sudo nano /var/lib/docker/volumes/docker_multitone-config/_data/multitone.properties
```

### Configurações importantes para Linux

```properties
# FreeSWITCH (hostname do container Docker)
freeswitch.host=freeswitch
freeswitch.path=/usr/share/freeswitch/

# Interfaces habilitadas (ajustar conforme necessidade)
interfaces=HL7,MOBILE
```

Após alterar o properties, reinicie o Multitone:

```bash
docker-compose restart multitone
```

---

## 9. Estrutura de Arquivos no Projeto

```
Servidor-Multitone-main/
├── Docker/
│   ├── Dockerfile              ← Original (usa WAR pré-compilado)
│   ├── Dockerfile.multistage   ← Novo (compila do fonte)
│   ├── docker-compose.yml      ← Orquestração dos 3 serviços
│   ├── .env.example            ← Modelo de configuração
│   ├── start-tomcat.sh         ← Script de startup do Tomcat
│   ├── init.sh                 ← Script de inicialização
│   ├── context.xml             ← Config JNDI do Tomcat
│   └── shared/                 ← Libs compartilhadas (Axis, JAX-WS)
├── SQL/
│   ├── multitone_install.sql   ← Criação do banco (executado na 1ª vez)
│   └── UPDATE.sql              ← Atualizações do schema
├── src/                        ← Código-fonte Java
├── WebContent/                 ← Assets web + WEB-INF
└── build.xml                   ← Script de build Ant
```

---

## 10. Solução de Problemas

### O Multitone não inicia

```bash
# Verificar logs
docker-compose logs multitone

# Causa comum: MySQL ainda não está pronto
# Solução: aguardar healthcheck ou reiniciar
docker-compose restart multitone
```

### Erro de conexão com banco

```bash
# Verificar se MySQL está rodando
docker-compose ps mysql

# Testar conexão de dentro do container Multitone
docker exec -it multitone-server bash
mysql -h mysql -u multitone_user -p multitone
```

### FreeSWITCH não registra ramais

```bash
# Verificar logs do FreeSWITCH
docker-compose logs freeswitch

# Acessar console do FreeSWITCH
docker exec -it multitone-freeswitch fs_cli
```

### Recompilar após alteração no código-fonte

```bash
docker-compose down
docker-compose build
docker-compose up -d
```
