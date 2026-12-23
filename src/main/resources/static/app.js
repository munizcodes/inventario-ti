const $ = seletor => document.querySelector(seletor);
const api = '/api/equipamentos';
const estados = { DISPONIVEL: 'Disponível', EM_USO: 'Em uso', MANUTENCAO: 'Manutenção' };
const acoes = { RETIRAR: 'Retirar', DEVOLVER: 'Devolver', ENVIAR_MANUTENCAO: 'Enviar para manutenção',
  CONCLUIR_MANUTENCAO: 'Concluir manutenção', CADASTRO: 'Cadastro' };
const opcoes = { DISPONIVEL: ['RETIRAR','ENVIAR_MANUTENCAO'], EM_USO: ['DEVOLVER'],
  MANUTENCAO: ['CONCLUIR_MANUTENCAO'] };
let itens = [];
let selecionado;
const janela = $('#janela');

function texto(tag, valor) {
  const el = document.createElement(tag);
  el.textContent = valor;
  return el;
}

async function requisicao(url, dados) {
  const resposta = await fetch(url, dados ? {
    method: 'POST', headers: {'Content-Type': 'application/json'}, body: JSON.stringify(dados)
  } : {});
  const json = await resposta.json();
  if (!resposta.ok) throw Error(json.erro || 'Não foi possível completar a operação.');
  return json;
}

function desenhar() {
  $('#totais').replaceChildren();
  for (const [estado, nome] of Object.entries({todos: 'Total', ...estados})) {
    const cartao = texto('article', nome);
    cartao.append(texto('b', itens.filter(i => estado === 'todos' || i.estado === estado).length));
    $('#totais').append(cartao);
  }
  const busca = $('#busca').value.trim().toLowerCase();
  const filtro = $('#filtro').value;
  const lista = itens.filter(i => (!filtro || i.estado === filtro) &&
    [i.nome,i.categoria,i.patrimonio,i.responsavel].join(' ').toLowerCase().includes(busca));
  $('tbody').replaceChildren();
  $('#vazio').hidden = lista.length > 0;
  $('#vazio').textContent = itens.length ? 'Nenhum resultado para esses filtros.' :
    'Cadastre o primeiro equipamento para começar a acompanhar as movimentações.';
  for (const i of lista) {
    const linha = $('tbody').insertRow();
    linha.insertCell().textContent = i.patrimonio;
    const nome = linha.insertCell();
    nome.append(texto('span', i.nome), texto('small', i.categoria));
    const etiqueta = texto('em', estados[i.estado]);
    etiqueta.className = i.estado;
    linha.insertCell().append(etiqueta);
    linha.insertCell().textContent = i.responsavel || '—';
    const abrir = texto('button', 'Gerenciar');
    abrir.className = 'leve';
    abrir.onclick = () => exibir(i);
    linha.insertCell().append(abrir);
  }
}

async function atualizar() {
  try {
    itens = await requisicao(api);
    $('#aviso').textContent = '';
    desenhar();
  } catch { $('#aviso').textContent = 'Falha ao carregar inventário. Recarregue a página.'; }
}

function rotulo() {
  $('#rotulo').textContent = $('#acao').value === 'RETIRAR' ? 'Responsável' : 'Observação';
}

async function exibir(item) {
  selecionado = item;
  $('#cadastro').hidden = !!item;
  $('#movimento').hidden = !item;
  $('#cadastro').reset();
  $('#movimento').reset();
  $('#erro').textContent = '';
  $('#historico').replaceChildren();
  $('h2').textContent = item ? item.patrimonio : 'Novo equipamento';
  $('#info').textContent = item ? item.nome + ' · ' + estados[item.estado] : 'Use um código único, com letras, números e hífens.';
  if (item) {
    $('#acao').replaceChildren(...opcoes[item.estado].map(a => new Option(acoes[a], a)));
    rotulo();
  }
  janela.showModal();
  if (!item) return;
  try {
    const eventos = await requisicao(api + '/' + item.patrimonio + '/historico');
    if (selecionado !== item) return;
    $('#historico').replaceChildren(texto('h3', 'Histórico'));
    for (const e of eventos) {
      const p = texto('p', acoes[e.acao] + ' · ' + e.detalhe);
      p.append(texto('small', new Date(e.instante).toLocaleString('pt-BR')));
      $('#historico').append(p);
    }
  } catch { $('#erro').textContent = 'Não foi possível carregar o histórico.'; }
}

async function enviar(evento) {
  evento.preventDefault();
  const botao = evento.target.querySelector('button');
  botao.disabled = true;
  try {
    const dados = Object.fromEntries(new FormData(evento.target));
    await requisicao(selecionado ? api + '/' + selecionado.patrimonio + '/movimentos' : api, dados);
    janela.close();
    await atualizar();
  } catch (e) {
    $('#erro').textContent = e.message;
    await atualizar();
  } finally { botao.disabled = false; }
}

for (const [id, nome] of Object.entries(estados)) $('#filtro').add(new Option(nome, id));
$('#acao').onchange = rotulo;
$('#novo').onclick = () => exibir(null);
$('#fechar').onclick = () => janela.close();
$('#busca').oninput = $('#filtro').onchange = desenhar;
$('#cadastro').onsubmit = $('#movimento').onsubmit = enviar;
atualizar();
