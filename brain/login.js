(function () {
  'use strict';
  var C = Castrapet;

  C.iniciar({ ativo: 'login', redirecionarLogado: true }).then(function () {
    var form = document.getElementById('form-login');
    var email = document.getElementById('email');
    var senha = document.getElementById('senha');
    var botao = form.querySelector('button[type="submit"]');

    form.addEventListener('submit', function (ev) {
      ev.preventDefault();
      C.limparErros(form);

      var ok = true;
      if (!C.emailValido(email.value)) { C.erroCampo(email, 'Informe um e-mail válido.'); ok = false; }
      if (!senha.value) { C.erroCampo(senha, 'Informe a senha.'); ok = false; }
      if (!ok) { return; }

      botao.disabled = true;
      C.http.post('/api/auth/login', { email: email.value.trim(), senha: senha.value }, { semRedirect: true })
        .then(function (user) {
          window.location.href = C.homeDoPerfil(user.perfil);
        })
        .catch(function (e) {
          senha.value = '';
          C.alertaForm(form, e.message);
          botao.disabled = false;
        });
    });
  });
})();
