(function () {
  'use strict';
  var C = Castrapet;

  C.iniciar({ ativo: 'cadastro', redirecionarLogado: true }).then(function () {
    var form = document.getElementById('form-cadastro');
    var f = {
      nome: document.getElementById('nome'),
      cpf: document.getElementById('cpf'),
      telefone: document.getElementById('telefone'),
      email: document.getElementById('email'),
      senha: document.getElementById('senha'),
      confirmacao: document.getElementById('confirmacao')
    };
    var botao = form.querySelector('button[type="submit"]');

    C.aplicarMascara(f.cpf, C.mascaraCpf);
    C.aplicarMascara(f.telefone, C.mascaraTelefone);

    function validar() {
      var ok = true;
      function falha(input, msg) { C.erroCampo(input, msg); ok = false; }

      if (f.nome.value.trim().length < 3) { falha(f.nome, 'Informe o nome completo.'); }
      if (!f.cpf.value.trim()) { falha(f.cpf, 'CPF é obrigatório.'); }
      else if (!C.cpfValido(f.cpf.value)) { falha(f.cpf, 'CPF inválido.'); }
      if (!f.telefone.value.trim()) { falha(f.telefone, 'Telefone é obrigatório.'); }
      else if (!C.telefoneValido(f.telefone.value)) { falha(f.telefone, 'Telefone inválido. Informe DDD + número.'); }
      if (!f.email.value.trim()) { falha(f.email, 'E-mail é obrigatório.'); }
      else if (!C.emailValido(f.email.value)) { falha(f.email, 'E-mail inválido.'); }
      if (!C.senhaValida(f.senha.value)) { falha(f.senha, 'A senha deve ter de 8 a 72 caracteres, com letra e número.'); }
      if (f.confirmacao.value !== f.senha.value) { falha(f.confirmacao, 'As senhas não conferem.'); }
      return ok;
    }

    form.addEventListener('submit', function (ev) {
      ev.preventDefault();
      C.limparErros(form);
      if (!validar()) { return; }

      botao.disabled = true;
      C.http.post('/api/auth/cadastro', {
        nome: f.nome.value.trim(),
        cpf: f.cpf.value,
        telefone: f.telefone.value,
        email: f.email.value.trim(),
        senha: f.senha.value
      }, { semRedirect: true })
        .then(function () {
          // entra automaticamente com as credenciais recém-criadas
          return C.http.post('/api/auth/login', { email: f.email.value.trim(), senha: f.senha.value }, { semRedirect: true });
        })
        .then(function (user) { window.location.href = C.homeDoPerfil(user.perfil); })
        .catch(function (e) {
          C.erroServidor(form, e);
          botao.disabled = false;
        });
    });
  });
})();
