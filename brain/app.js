/* Castrapet - utilitários compartilhados (API, layout, validação, máscaras).
 * Sem innerHTML com dados de usuário: todo texto é inserido via textContent (previne XSS). */
(function () {
  'use strict';

  var PAGINAS = '/skeleton/';
  var csrf = null;

  // ---------------------------------------------------------------- DOM
  function el(tag, props) {
    var node = document.createElement(tag);
    if (props) {
      Object.keys(props).forEach(function (k) {
        var v = props[k];
        if (v === null || v === undefined || v === false) { return; }
        if (k === 'class') { node.className = v; }
        else if (k === 'text') { node.textContent = v; }
        else if (k === 'on') { Object.keys(v).forEach(function (ev) { node.addEventListener(ev, v[ev]); }); }
        else { node.setAttribute(k, v === true ? '' : v); }
      });
    }
    for (var i = 2; i < arguments.length; i++) {
      var c = arguments[i];
      if (c === null || c === undefined || c === false) { continue; }
      if (Array.isArray(c)) {
        c.forEach(function (filho) { if (filho) { node.appendChild(filho); } });
        continue;
      }
      node.appendChild(typeof c === 'string' || typeof c === 'number' ? document.createTextNode(String(c)) : c);
    }
    return node;
  }

  function limpar(node) {
    while (node.firstChild) { node.removeChild(node.firstChild); }
  }

  // ---------------------------------------------------------------- API
  function obterCsrf(forcar) {
    if (csrf && !forcar) { return Promise.resolve(csrf); }
    return fetch('/api/auth/csrf', { credentials: 'same-origin', headers: { Accept: 'application/json' } })
      .then(function (r) {
        if (!r.ok) { throw new Error('csrf'); }
        return r.json();
      })
      .then(function (c) { csrf = c; return c; });
  }

  function erroDeRede() {
    return { status: 0, message: 'Não foi possível conectar ao servidor. Tente novamente.', errors: {} };
  }

  function api(method, url, body, opcoes, tentouCsrf) {
    opcoes = opcoes || {};
    var headers = { Accept: 'application/json' };
    var init = { method: method, headers: headers, credentials: 'same-origin' };
    var preparar = Promise.resolve();
    if (method !== 'GET') {
      preparar = obterCsrf(tentouCsrf).then(function (c) { headers[c.headerName] = c.token; });
    }
    if (body !== undefined) {
      headers['Content-Type'] = 'application/json';
      init.body = JSON.stringify(body);
    }
    return preparar.then(function () { return fetch(url, init); })
      .catch(function () { throw erroDeRede(); })
      .then(function (resp) {
        if (resp.status === 403 && method !== 'GET' && !tentouCsrf) {
          return api(method, url, body, opcoes, true); // token expirado: renova e repete uma vez
        }
        if (resp.status === 401 && !opcoes.semRedirect) {
          window.location.href = PAGINAS + 'login.html';
          return new Promise(function () { /* navegando */ });
        }
        if (resp.status === 204) { return null; }
        return resp.json().catch(function () { return {}; }).then(function (dados) {
          if (!resp.ok) {
            throw {
              status: resp.status,
              message: (dados && dados.message) || 'Não foi possível concluir a operação.',
              errors: (dados && dados.errors) || {}
            };
          }
          return dados;
        });
      });
  }

  var http = {
    get: function (url, o) { return api('GET', url, undefined, o); },
    post: function (url, body, o) { return api('POST', url, body === undefined ? {} : body, o); },
    patch: function (url, body, o) { return api('PATCH', url, body, o); }
  };

  // ---------------------------------------------------------------- Layout / sessão
  function homeDoPerfil(perfil) {
    if (perfil === 'VETERINARIO') { return PAGINAS + 'vet.html'; }
    if (perfil === 'ADMIN') { return PAGINAS + 'admin.html'; }
    if (perfil === 'TUTOR') { return PAGINAS + 'agendamento.html'; }
    return PAGINAS + 'home.html';
  }

  function menu(user) {
    var itens = [{ href: 'home.html', texto: 'Início', id: 'home' }, { href: 'duvidas.html', texto: 'Dúvidas', id: 'duvidas' }];
    if (!user) {
      itens.push({ href: 'login.html', texto: 'Entrar', id: 'login' });
      itens.push({ href: 'cadastro.html', texto: 'Cadastre-se', id: 'cadastro', cta: true });
    } else if (user.perfil === 'TUTOR') {
      itens.push({ href: 'agendamento.html', texto: 'Agendar', id: 'agendamento' });
      itens.push({ href: 'historico.html', texto: 'Meus agendamentos', id: 'historico' });
    } else if (user.perfil === 'VETERINARIO') {
      itens.push({ href: 'vet.html', texto: 'Painel do veterinário', id: 'vet' });
    } else if (user.perfil === 'ADMIN') {
      itens.push({ href: 'admin.html', texto: 'Painel do administrador', id: 'admin' });
    }
    return itens;
  }

  function sair() {
    return http.post('/api/auth/logout', {}, { semRedirect: true })
      .catch(function () { /* mesmo com falha, volta para o início */ })
      .then(function () { csrf = null; window.location.href = PAGINAS + 'home.html'; });
  }

  function desenharCabecalho(user, ativo) {
    var host = document.getElementById('cabecalho');
    if (!host) { return; }
    limpar(host);
    var nav = el('nav', { class: 'site-nav', 'aria-label': 'Principal' });
    menu(user).forEach(function (i) {
      nav.appendChild(el('a', {
        href: PAGINAS + i.href, text: i.texto, class: i.cta ? 'cta' : null,
        'aria-current': i.id === ativo ? 'page' : null
      }));
    });
    if (user) {
      nav.appendChild(el('span', { class: 'quem', text: user.nome }));
      nav.appendChild(el('button', { type: 'button', class: 'link', text: 'Sair', on: { click: sair } }));
    }
    host.appendChild(el('div', { class: 'inner' },
      el('a', { class: 'brand', href: PAGINAS + 'home.html', 'aria-label': 'Página inicial' },
        el('img', { src: '/assets/logo.png', alt: 'Serviço Social - Castração de Animais', width: '64', height: '64' })),
      nav));
  }

  /**
   * Inicializa a página.
   * opcoes.perfis: lista de perfis permitidos (página protegida) ou omitido (página pública).
   * opcoes.ativo: id do item de menu atual.
   * opcoes.redirecionarLogado: em páginas de login/cadastro, envia quem já está logado ao seu painel.
   * Resolve com o usuário (ou null em páginas públicas sem sessão).
   */
  function iniciar(opcoes) {
    opcoes = opcoes || {};
    return http.get('/api/auth/me', { semRedirect: true })
      .catch(function () { return null; })
      .then(function (user) {
        if (opcoes.perfis) {
          if (!user) { window.location.href = PAGINAS + 'login.html'; return new Promise(function () {}); }
          if (opcoes.perfis.indexOf(user.perfil) === -1) {
            window.location.href = homeDoPerfil(user.perfil);
            return new Promise(function () {});
          }
        }
        if (opcoes.redirecionarLogado && user) {
          window.location.href = homeDoPerfil(user.perfil);
          return new Promise(function () {});
        }
        desenharCabecalho(user, opcoes.ativo);
        return user;
      });
  }

  // ---------------------------------------------------------------- Validação / máscaras
  function digitos(v) { return String(v || '').replace(/\D/g, ''); }

  function cpfValido(valor) {
    var c = digitos(valor);
    if (c.length !== 11 || /^(\d)\1+$/.test(c)) { return false; }
    function dv(tam) {
      var soma = 0;
      for (var i = 0; i < tam; i++) { soma += parseInt(c.charAt(i), 10) * (tam + 1 - i); }
      var r = (soma * 10) % 11;
      return r === 10 ? 0 : r;
    }
    return dv(9) === parseInt(c.charAt(9), 10) && dv(10) === parseInt(c.charAt(10), 10);
  }

  function telefoneValido(valor) {
    var t = digitos(valor);
    if (t.length !== 10 && t.length !== 11) { return false; }
    if (t.charAt(0) === '0' || t.charAt(1) === '0') { return false; }
    return t.length === 10 || t.charAt(2) === '9';
  }

  function emailValido(v) { return /^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(String(v || '').trim()); }

  function senhaValida(s) {
    s = String(s || '');
    return s.length >= 8 && s.length <= 72 && /[A-Za-zÀ-ÿ]/.test(s) && /\d/.test(s);
  }

  function mascaraCpf(v) {
    var d = digitos(v).slice(0, 11);
    return d.replace(/^(\d{3})(\d)/, '$1.$2').replace(/^(\d{3})\.(\d{3})(\d)/, '$1.$2.$3')
      .replace(/\.(\d{3})(\d)/, '.$1-$2');
  }

  function mascaraTelefone(v) {
    var d = digitos(v).slice(0, 11);
    if (d.length <= 2) { return d.length ? '(' + d : ''; }
    if (d.length <= 6) { return '(' + d.slice(0, 2) + ') ' + d.slice(2); }
    if (d.length <= 10) { return '(' + d.slice(0, 2) + ') ' + d.slice(2, 6) + '-' + d.slice(6); }
    return '(' + d.slice(0, 2) + ') ' + d.slice(2, 3) + ' ' + d.slice(3, 7) + '-' + d.slice(7);
  }

  function aplicarMascara(input, fn) {
    input.addEventListener('input', function () { input.value = fn(input.value); });
  }

  // ---------------------------------------------------------------- Erros de formulário
  function erroCampo(input, mensagem) {
    var campo = input.closest('.campo');
    if (!campo) { return; }
    campo.classList.add('invalido');
    input.setAttribute('aria-invalid', 'true');
    var span = campo.querySelector('.erro');
    if (!span) {
      span = el('span', { class: 'erro', role: 'alert' });
      campo.appendChild(span);
    }
    span.textContent = mensagem;
  }

  function limparErros(form) {
    form.querySelectorAll('.campo.invalido').forEach(function (c) { c.classList.remove('invalido'); });
    form.querySelectorAll('[aria-invalid]').forEach(function (i) { i.removeAttribute('aria-invalid'); });
    form.querySelectorAll('.campo .erro').forEach(function (s) { s.remove(); });
    var alerta = form.querySelector('.alerta[data-form-alerta]');
    if (alerta) { alerta.hidden = true; }
  }

  function alertaForm(form, mensagem, tipo) {
    var a = form.querySelector('.alerta[data-form-alerta]');
    if (!a) {
      a = el('div', { class: 'alerta', 'data-form-alerta': 'true', role: 'alert' });
      form.insertBefore(a, form.firstChild);
    }
    a.className = 'alerta ' + (tipo || 'erro');
    a.textContent = mensagem;
    a.hidden = false;
  }

  /** Exibe os erros por campo devolvidos pelo servidor ({campo: mensagem}). */
  function erroServidor(form, e) {
    var restante = false;
    var erros = (e && e.errors) || {};
    Object.keys(erros).forEach(function (nome) {
      var input = form.querySelector('[name="' + nome + '"]');
      if (input) { erroCampo(input, erros[nome]); } else { restante = true; }
    });
    if (!Object.keys(erros).length || restante) {
      alertaForm(form, (e && e.message) || 'Erro inesperado.');
    } else {
      alertaForm(form, e.message);
    }
  }

  // ---------------------------------------------------------------- Formatação
  var ROTULOS = {
    status: { AGENDADO: 'Agendado', EM_ATENDIMENTO: 'Em atendimento', CONCLUIDO: 'Concluído', CANCELADO: 'Cancelado', NAO_APTO: 'Não apto' },
    especie: { GATO: 'Gato', CAO: 'Cão' },
    porte: { PEQUENO: 'Pequeno', MEDIO: 'Médio', GRANDE: 'Grande' },
    sexo: { MACHO: 'Macho', FEMEA: 'Fêmea' },
    perfil: { TUTOR: 'Tutor', VETERINARIO: 'Veterinário', ADMIN: 'Administrador' }
  };

  function rotulo(tipo, valor) { return (ROTULOS[tipo] && ROTULOS[tipo][valor]) || valor || ''; }

  function formatarData(iso) {
    var m = /^(\d{4})-(\d{2})-(\d{2})/.exec(iso || '');
    return m ? m[3] + '/' + m[2] + '/' + m[1] : (iso || '');
  }

  function formatarDataHora(iso) {
    var d = new Date(iso);
    return isNaN(d.getTime()) ? '' : d.toLocaleString('pt-BR', { timeZone: 'America/Sao_Paulo' });
  }

  function hojeISO() {
    var p = new Intl.DateTimeFormat('en-CA', { timeZone: 'America/Sao_Paulo', year: 'numeric', month: '2-digit', day: '2-digit' }).format(new Date());
    return p;
  }

  function somarDias(iso, dias) {
    var d = new Date(iso + 'T12:00:00');
    d.setDate(d.getDate() + dias);
    return d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0') + '-' + String(d.getDate()).padStart(2, '0');
  }

  function badgeStatus(status) {
    return el('span', { class: 'badge ' + status, text: rotulo('status', status) });
  }

  window.Castrapet = {
    el: el, limpar: limpar, http: http, iniciar: iniciar, sair: sair, homeDoPerfil: homeDoPerfil,
    cpfValido: cpfValido, telefoneValido: telefoneValido, emailValido: emailValido, senhaValida: senhaValida,
    mascaraCpf: mascaraCpf, mascaraTelefone: mascaraTelefone, aplicarMascara: aplicarMascara,
    erroCampo: erroCampo, limparErros: limparErros, alertaForm: alertaForm, erroServidor: erroServidor,
    rotulo: rotulo, formatarData: formatarData, formatarDataHora: formatarDataHora,
    hojeISO: hojeISO, somarDias: somarDias, badgeStatus: badgeStatus
  };
})();
