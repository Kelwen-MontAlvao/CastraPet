(function () {
  'use strict';
  var C = Castrapet;

  C.iniciar({ perfis: ['TUTOR'], ativo: 'agendamento' }).then(function () {
    var form = document.getElementById('form-agendamento');
    var info = document.getElementById('vagas-info');
    var botao = form.querySelector('button[type="submit"]');
    var campo = function (n) { return form.elements[n]; };

    var hoje = C.hojeISO();
    campo('data').min = hoje;
    campo('data').max = C.somarDias(hoje, 180);

    function diaDaSemana(iso) { return new Date(iso + 'T12:00:00').getDay(); }

    campo('data').addEventListener('change', function () {
      var d = campo('data').value;
      info.textContent = '';
      if (!d) { return; }
      if (diaDaSemana(d) === 0) { info.textContent = 'Não há atendimento aos domingos.'; return; }
      C.http.get('/api/tutor/vagas?data=' + encodeURIComponent(d)).then(function (v) {
        info.textContent = v.vagasRestantes > 0
          ? v.vagasRestantes + ' vaga(s) disponível(is) nesta data.'
          : 'Não há vagas nesta data. Escolha outra.';
      }).catch(function () { info.textContent = ''; });
    });

    function validar() {
      var ok = true;
      function falha(nome, msg) { C.erroCampo(campo(nome), msg); ok = false; }

      if (campo('petNome').value.trim().length < 2) { falha('petNome', 'Informe o nome do pet.'); }
      if (!campo('especie').value) { falha('especie', 'Selecione a espécie.'); }
      if (!campo('sexo').value) { falha('sexo', 'Selecione o sexo.'); }
      if (!campo('porte').value) { falha('porte', 'Selecione o porte.'); }
      if (!campo('idade').value.trim()) { falha('idade', 'Informe a idade.'); }

      var peso = parseFloat(campo('pesoKg').value.replace(',', '.'));
      if (!/^\d{1,3}([.,]\d{1,2})?$/.test(campo('pesoKg').value.trim()) || !(peso >= 0.1 && peso <= 120)) {
        falha('pesoKg', 'Informe um peso válido entre 0,1 e 120 kg.');
      }
      if (!campo('vacinacaoEmDia').value) { falha('vacinacaoEmDia', 'Informe a situação da vacinação.'); }

      var d = campo('data').value;
      if (!d) { falha('data', 'Selecione a data.'); }
      else if (d < hoje) { falha('data', 'A data não pode estar no passado.'); }
      else if (d > C.somarDias(hoje, 180)) { falha('data', 'Data muito distante.'); }
      else if (diaDaSemana(d) === 0) { falha('data', 'Não há atendimento aos domingos.'); }
      return ok;
    }

    form.addEventListener('submit', function (ev) {
      ev.preventDefault();
      C.limparErros(form);
      if (!validar()) { return; }

      botao.disabled = true;
      C.http.post('/api/tutor/agendamentos', {
        petNome: campo('petNome').value.trim(),
        especie: campo('especie').value,
        porte: campo('porte').value,
        sexo: campo('sexo').value,
        idade: campo('idade').value.trim(),
        pesoKg: parseFloat(campo('pesoKg').value.replace(',', '.')),
        vacinacaoEmDia: campo('vacinacaoEmDia').value === 'true',
        observacoes: campo('observacoes').value.trim() || null,
        data: campo('data').value
      }).then(function () {
        window.location.href = '/skeleton/historico.html?novo=1';
      }).catch(function (e) {
        C.erroServidor(form, e);
        botao.disabled = false;
      });
    });
  });
})();
