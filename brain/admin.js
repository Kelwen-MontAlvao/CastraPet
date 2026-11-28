(function () {
  'use strict';
  var C = Castrapet;
  var el = C.el;

  C.iniciar({ perfis: ['ADMIN'], ativo: 'admin' }).then(function (eu) {
    var resumo = document.getElementById('resumo');
    var tbody = document.getElementById('usuarios');
    var msg = document.getElementById('msg');
    var form = document.getElementById('form-usuario');
    var filtro = document.getElementById('f-perfil');
    var campoCrmv = document.getElementById('campo-crmv');

    C.aplicarMascara(form.elements.telefone, C.mascaraTelefone);

    function aviso(texto, tipo) {
      msg.className = 'alerta ' + tipo;
      msg.textContent = texto;
      msg.hidden = false;
    }

    function stat(valor, rotulo) {
      return el('div', { class: 'stat' },
        el('div', { class: 'valor', text: String(valor) }),
        el('div', { class: 'rotulo', text: rotulo }));
    }

    function carregarResumo() {
      return C.http.get('/api/admin/resumo').then(function (r) {
        C.limpar(resumo);
        var s = r.agendamentosPorStatus;
        [
          [r.agendamentosHoje + ' / ' + r.vagasPorDia, 'Agendamentos hoje / vagas por dia'],
          [s.AGENDADO, 'Agendados'],
          [s.EM_ATENDIMENTO, 'Em atendimento'],
          [s.CONCLUIDO, 'Concluídos'],
          [s.NAO_APTO, 'Não aptos'],
          [s.CANCELADO, 'Cancelados'],
          [r.tutores, 'Tutores cadastrados'],
          [r.veterinarios, 'Veterinários']
        ].forEach(function (i) { resumo.appendChild(stat(i[0], i[1])); });
      }).catch(function (e) { aviso(e.message, 'erro'); });
    }

    function alternar(u) {
      var ativar = !u.ativo;
      var acao = ativar ? 'reativar' : 'desativar';
      if (!window.confirm('Deseja ' + acao + ' o usuário ' + u.nome + '?')) { return; }
      C.http.patch('/api/admin/usuarios/' + encodeURIComponent(u.id) + '/ativo', { ativo: ativar })
        .then(function () { aviso('Usuário atualizado.', 'ok'); return carregarUsuarios(); })
        .catch(function (e) { aviso(e.message, 'erro'); });
    }

    function carregarUsuarios() {
      var url = '/api/admin/usuarios' + (filtro.value ? '?perfil=' + encodeURIComponent(filtro.value) : '');
      return C.http.get(url).then(function (lista) {
        C.limpar(tbody);
        if (!lista.length) {
          tbody.appendChild(el('tr', null, el('td', { colspan: '6', class: 'muted', text: 'Nenhum usuário encontrado.' })));
          return;
        }
        lista.forEach(function (u) {
          var acao = u.id === eu.id
            ? el('span', { class: 'small muted', text: 'Você' })
            : el('button', {
              type: 'button', class: 'btn sm ' + (u.ativo ? 'outline' : ''),
              text: u.ativo ? 'Desativar' : 'Reativar', on: { click: function () { alternar(u); } }
            });
          tbody.appendChild(el('tr', null,
            el('td', { text: u.nome }),
            el('td', { text: u.email }),
            el('td', { text: C.rotulo('perfil', u.perfil) }),
            el('td', { text: u.crmv || '—' }),
            el('td', null, el('span', { class: 'badge ' + (u.ativo ? 'ativo' : 'inativo'), text: u.ativo ? 'Ativo' : 'Inativo' })),
            el('td', null, acao)));
        });
      }).catch(function (e) { aviso(e.message, 'erro'); });
    }

    function atualizarCrmv() {
      var vet = form.elements.perfil.value === 'VETERINARIO';
      campoCrmv.hidden = !vet;
      if (!vet) { form.elements.crmv.value = ''; }
    }

    form.elements.perfil.addEventListener('change', atualizarCrmv);
    filtro.addEventListener('change', carregarUsuarios);

    form.addEventListener('submit', function (ev) {
      ev.preventDefault();
      C.limparErros(form);
      msg.hidden = true;
      var f = form.elements;
      var ok = true;
      function falha(input, texto) { C.erroCampo(input, texto); ok = false; }

      if (f.nome.value.trim().length < 3) { falha(f.nome, 'Informe o nome completo.'); }
      if (!C.emailValido(f.email.value)) { falha(f.email, 'E-mail inválido.'); }
      if (f.perfil.value === 'VETERINARIO' && !/^[A-Za-z0-9./-]{3,20}$/.test(f.crmv.value.trim())) {
        falha(f.crmv, 'Informe um CRMV válido.');
      }
      if (f.telefone.value.trim() && !C.telefoneValido(f.telefone.value)) { falha(f.telefone, 'Telefone inválido.'); }
      if (!C.senhaValida(f.senha.value)) { falha(f.senha, 'A senha deve ter de 8 a 72 caracteres, com letra e número.'); }
      if (!ok) { return; }

      C.http.post('/api/admin/usuarios', {
        nome: f.nome.value.trim(),
        email: f.email.value.trim(),
        perfil: f.perfil.value,
        crmv: f.perfil.value === 'VETERINARIO' ? f.crmv.value.trim() : null,
        telefone: f.telefone.value.trim() || null,
        senha: f.senha.value
      }).then(function () {
        form.reset();
        atualizarCrmv();
        aviso('Usuário criado com sucesso. Informe a senha provisória a ele por um canal seguro.', 'ok');
        return Promise.all([carregarUsuarios(), carregarResumo()]);
      }).catch(function (e) { C.erroServidor(form, e); });
    });

    atualizarCrmv();
    carregarResumo();
    carregarUsuarios();
  });
})();
