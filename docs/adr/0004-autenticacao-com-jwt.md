# ADR 0004: Autenticação com JWT e usuário único na configuração

- **Status:** aceito
- **Data:** 28/12/2026

## Contexto

A API vai ficar pública na internet e hoje qualquer pessoa pode ler e alterar os dados. O app tem um único usuário. O front-end será publicado no Cloudflare Pages, em um domínio diferente do da API, e usado principalmente pelo celular.

## Opções

### Como manter o usuário logado

1. **JWT no header `Authorization`:** a API assina um token com validade e não guarda nada.
   - Prós: funciona com o front em outro domínio; como não usa cookie, dispensa a proteção contra CSRF.
   - Contras: não dá para cancelar um token antes de vencer; o front precisa guardá-lo em um lugar que o JavaScript consegue ler.
2. **Sessão no servidor com cookie `HttpOnly`:**
   - Prós: logout de verdade; o JavaScript não lê o cookie.
   - Contras: exige CSRF; com front e API em sites diferentes o cookie é de terceiros, e o Safari o bloqueia por padrão.
3. **JWT em cookie `HttpOnly`:**
   - Prós: o JavaScript não lê o token e a API não guarda estado.
   - Contras: mesmos problemas de CSRF e de cookie de terceiros da opção 2.

### Onde fica a credencial

1. **Variáveis de ambiente**, com usuário e hash BCrypt da senha.
   - Prós: sem tabela nem migration; a senha em texto nunca é guardada.
   - Contras: trocar a senha exige mudar a variável e reiniciar a API.
2. **Tabela de usuários:**
   - Prós: caminho natural para vários usuários; permite trocar a senha sem reiniciar.
   - Contras: mais código e é preciso definir como o primeiro usuário é criado.

### Validade do token

1. **12 horas, sem refresh token:** simples, um login por dia de uso. Um token vazado vale até 12 horas.
2. **1 hora, sem refresh token:** janela menor, mas exige login a cada hora.
3. **15 minutos com refresh token:** mais seguro, mas exige guardar e revogar refresh tokens.

## Decisão

- **JWT no header**, assinado com HS256, usando o suporte do próprio Spring Security (resource server).
- **Credencial em variáveis de ambiente**, por enquanto.
- **Validade de 12 horas**, configurável por `JWT_EXPIRATION`, sem refresh token.

## Consequências

- Todo endpoint exige token, exceto o login, o health e a documentação do Swagger. Um endpoint novo já nasce protegido.
- Sem usuário, hash ou chave válidos, a API não sobe.
- Não há endpoint de logout: o front descarta o token. Para invalidar todos os tokens de uma vez, troca-se o `JWT_SECRET`. Trocar só a senha não invalida os tokens já emitidos.
- Migrar para uma tabela de usuários depois significa trocar o `UserDetailsService`.
- O login ainda não limita tentativas de senha. Isso é obrigatório antes do deploy (Marco 6).
- Onde o front guarda o token será decidido no ADR 0006.
