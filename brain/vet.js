(function () {
  'use strict';
  var C = Castrapet;
  var el = C.el;

  C.iniciar({ perfis: ['VETERINARIO'], ativo: 'vet' }).then(function (user) {
    var filtros = document.getElementById('filtros');
    var fila = document.getElementById('fila');
    var legenda = document.getElementById('legenda');
    var msg = document.getElementById('msg');
    var fundo = document.getElementById('modal-fundo');
    var form = document.getElementById('form-atendimento');
    var atual = null;

    function aviso(texto, tipo) {
      msg.className = 'alerta ' + tipo;
      msg.textContent = texto;
      msg.hidden = false;
    }

    function limparAviso() { msg.hidden = true; }

    function carregar() {
      var params = [];
      if (filtros.elements.data.value) { params.push('data=' + encodeURIComponent(filtros.elements.data.value)); }
      if (filtros.elements.status.value) { params.push('status=' + encodeURIComponent(filtros.elements.status.value)); }
      return C.http.get('/api/vet/agendamentos' + (params.length ? '?' + params.join('&') : ''))
        .then(desenhar)
        .catch(function (e) { aviso(e.message, 'erro'); });
    }

    function detalhes(a) {
      var partes = [
        C.rotulo('especie', a.especie) + ' · ' + C.rotulo('sexo', a.sexo) + ' · ' + C.rotulo('porte', a.porte),
        'Idade: ' + a.idade + ' · ' + String(a.pesoKg).replace('.', ',') + ' kg',
        'Vacinação: ' + (a.vacinacaoEmDia ? 'em dia' : 'pendente')
      ];
      var cel = el('td');
      partes.forEach(function (p) { cel.appendChild(el('div', { text: p })); });
      if (a.observacoes) { cel.appendChild(el('div', { class: 'small muted', text: 'Obs.: ' + a.observacoes })); }
      return cel;
    }

    function acoes(a) {
      var cel = el('div', { class: 'acoes' });
      if (a.status === 'AGENDADO') {
        cel.appendChild(el('button', { type: 'button', class: 'btn sm', text: 'Iniciar', on: { click: function () { iniciar(a); } } }));
      }
      if (a.status === 'EM_ATENDIMENTO' && a.veterinarioId === user.id) {
        cel.appendChild(el('button', { type: 'button', class: 'btn orange sm', text: 'Registrar', on: { click: function () { abrir(a); } } }));
      }
      return el('td', null, cel);
    }

    function desenhar(lista) {
      C.limpar(fila);
      legenda.textContent = lista.length + ' agendamento(s)';
      if (!lista.length) {
        fila.appendChild(el('tr', null, el('td', { colspan: '6', class: 'muted', text: 'Nenhum agendamento encontrado.' })));
        return;
      }
      lista.forEach(function (a) {
        var tutor = el('td', null,
          el('div', { text: a.tutorNome || '' }),
          el('div', { class: 'small muted', text: a.tutorTelefone ? C.mascaraTelefone(a.tutorTelefone) : '' }));
        var situacao = el('td', null, C.badgeStatus(a.status),
          a.veterinarioNome ? el('div', { class: 'small muted', text: 'Dr(a). ' + a.veterinarioNome }) : null);
        fila.appendChild(el('tr', null,
          el('td', { text: C.formatarData(a.data) }),
          el('td', null, el('strong', { text: a.petNome })),
          detalhes(a), tutor, situacao, acoes(a)));
      });
    }

    function iniciar(a) {
      limparAviso();
      C.http.post('/api/vet/agendamentos/' + encodeURIComponent(a.id) + '/iniciar')
        .then(function () { aviso('Atendimento de ' + a.petNome + ' iniciado.', 'ok'); return carregar(); })
        .catch(function (e) { aviso(e.message, 'erro'); carregar(); });
    }

    function abrir(a) {
      atual = a;
      C.limparErros(form);
      form.reset();
      form.elements.pesoKg.value = String(a.pesoKg).replace('.', ',');
      document.getElementById('modal-pet').textContent =
        a.petNome + ' · ' + C.rotulo('especie', a.especie) + ' · tutor: ' + (a.tutorNome || '');
      fundo.hidden = false;
      form.elements.pesoKg.focus();
    }

    function fechar() { fundo.hidden = true; atual = null; }

    document.getElementById('modal-cancelar').addEventListener('click', fechar);
    fundo.addEventListener('click', function (ev) { if (ev.target === fundo) { fechar(); } });
    document.addEventListener('keydown', function (ev) { if (ev.key === 'Escape' && !fundo.hidden) { fechar(); } });

    form.addEventListener('submit', function (ev) {
      ev.preventDefault();
      C.limparErros(form);
      var ok = true;
      var peso = parseFloat(form.elements.pesoKg.value.replace(',', '.'));
      if (!/^\d{1,3}([.,]\d{1,2})?$/.test(form.elements.pesoKg.value.trim()) || !(peso >= 0.1 && peso <= 120)) {
        C.erroCampo(form.elements.pesoKg, 'Peso inválido (0,1 a 120 kg).'); ok = false;
      }
      if (!form.elements.aptoParaCirurgia.value) { C.erroCampo(form.elements.aptoParaCirurgia, 'Informe se está apto.'); ok = false; }
      if (!ok || !atual) { return; }

      var apto = form.elements.aptoParaCirurgia.value === 'true';
      if (!apto && !window.confirm('Registrar o pet como NÃO apto encerrará o atendimento. Continuar?')) { return; }

      C.http.post('/api/vet/agendamentos/' + encodeURIComponent(atual.id) + '/finalizar', {
        pesoKg: peso,
        aptoParaCirurgia: apto,
        anestesia: form.elements.anestesia.value.trim() || null,
        medicacao: form.elements.medicacao.value.trim() || null,
        intercorrencias: form.elements.intercorrencias.value.trim() || null,
        orientacoesPosOperatorio: form.elements.orientacoesPosOperatorio.value.trim() || null,
        observacoes: form.elements.observacoes.value.trim() || null
      }).then(function () {
        var nome = atual.petNome;
        fechar();
        aviso('Atendimento de ' + nome + ' finalizado.', 'ok');
        return carregar();
      }).catch(function (e) { C.erroServidor(form, e); });
    });

    filtros.addEventListener('submit', function (ev) { ev.preventDefault(); limparAviso(); carregar(); });
    document.getElementById('hoje').addEventListener('click', function () {
      filtros.elements.data.value = C.hojeISO();
      limparAviso();
      carregar();
    });

    filtros.elements.data.value = C.hojeISO();
    carregar();
  });
})();
