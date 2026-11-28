(function () {
  'use strict';
  var C = Castrapet;
  var el = C.el;

  C.iniciar({ perfis: ['TUTOR'], ativo: 'historico' }).then(function () {
    var lista = document.getElementById('lista');
    var aviso = document.getElementById('aviso');
    var abas = document.querySelectorAll('.abas button');
    var todos = [];
    var filtro = '';

    if (/(^|&|\?)novo=1/.test(window.location.search)) { aviso.hidden = false; }

    function linha(rotulo, valor) {
      return [el('dt', { text: rotulo }), el('dd', { text: valor })];
    }

    function resultado(a) {
      var at = a.atendimento;
      if (!at) { return null; }
      var partes = [at.aptoParaCirurgia
        ? 'Procedimento realizado.'
        : 'O pet não foi considerado apto para a cirurgia nesta data.'];
      if (at.orientacoesPosOperatorio) { partes.push('Orientações: ' + at.orientacoesPosOperatorio); }
      return el('div', { class: 'nota' }, partes.map(function (t) { return el('p', { text: t }); }));
    }

    function cartao(a) {
      var dl = el('dl');
      [].concat(
        linha('Data', C.formatarData(a.data)),
        linha('Espécie', C.rotulo('especie', a.especie)),
        linha('Porte', C.rotulo('porte', a.porte)),
        linha('Sexo', C.rotulo('sexo', a.sexo)),
        linha('Idade', a.idade),
        linha('Peso', String(a.pesoKg).replace('.', ',') + ' kg'),
        linha('Vacinação', a.vacinacaoEmDia ? 'Em dia' : 'Pendente')
      ).forEach(function (n) { dl.appendChild(n); });

      var acoes = el('div', { class: 'acoes' });
      if (a.status === 'AGENDADO') {
        acoes.appendChild(el('button', {
          type: 'button', class: 'btn outline sm', text: 'Cancelar agendamento',
          on: { click: function () { cancelar(a); } }
        }));
      }

      return el('article', { class: 'pet-item' },
        el('header', null, el('h3', { text: a.petNome }), C.badgeStatus(a.status)),
        dl, resultado(a), acoes.childNodes.length ? acoes : null);
    }

    function desenhar() {
      C.limpar(lista);
      var itens = todos.filter(function (a) { return !filtro || a.especie === filtro; });
      if (!itens.length) {
        lista.appendChild(el('p', { class: 'muted', text: 'Nenhum agendamento encontrado.' }));
        return;
      }
      itens.forEach(function (a) { lista.appendChild(cartao(a)); });
    }

    function carregar() {
      return C.http.get('/api/tutor/agendamentos').then(function (dados) {
        todos = dados;
        desenhar();
      }).catch(function (e) {
        C.limpar(lista);
        lista.appendChild(el('div', { class: 'alerta erro', role: 'alert', text: e.message }));
      });
    }

    function cancelar(a) {
      if (!window.confirm('Deseja realmente cancelar o agendamento de ' + a.petNome + '?')) { return; }
      C.http.post('/api/tutor/agendamentos/' + encodeURIComponent(a.id) + '/cancelar')
        .then(carregar)
        .catch(function (e) { window.alert(e.message); });
    }

    abas.forEach(function (b) {
      b.addEventListener('click', function () {
        filtro = b.getAttribute('data-filtro');
        abas.forEach(function (x) { x.setAttribute('aria-pressed', x === b ? 'true' : 'false'); });
        desenhar();
      });
    });

    carregar();
  });
})();
