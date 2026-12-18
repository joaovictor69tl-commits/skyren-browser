# SKYREN Browser

Navegador Android com identidade visual minimalista premium e assistente de IA integrado à navegação.

## Objetivo do MVP

Entregar uma primeira versão Android utilizável com:
- Pesquisa Google e navegação por endereços web.
- Controles voltar, avançar e atualizar.
- Gerenciamento básico de abas.
- Favoritos e histórico locais.
- Acesso ao assistente de IA a partir da página aberta.

## Arquitetura inicial

- **Android:** Kotlin + Jetpack Compose.
- **Motor inicial:** Android WebView, encapsulado atrás de uma abstração para permitir avaliar outro motor no futuro.
- **Persistência local:** Room para dados estruturados e DataStore para preferências.
- **IA:** chamadas a um backend seguro; nenhuma chave privada de provedor será embutida no APK.
- **Conta/sincronização:** Supabase em uma fase posterior e opcional.

## Estado do projeto

Este repositório está na fase de planejamento e fundação. A documentação não significa que o aplicativo já foi implementado, compilado ou testado.

Consulte [ARCHITECTURE](docs/ARCHITECTURE.md) e [ROADMAP](docs/ROADMAP.md).

## Princípios

1. Privacidade e transparência por padrão.
2. Interface simples, rápida e consistente.
3. Recursos incrementais, testados em dispositivos reais.
4. Não prometer precisão ou proteção que ainda não tenha sido validada.
