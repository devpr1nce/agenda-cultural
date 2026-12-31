import { useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { api } from '../api/cliente';
import type { EventoResumo } from '../api/tipos';
import { Aviso } from '../componentes/Aviso';
import { Botao, BotaoLink } from '../componentes/Botao';
import { Campo } from '../componentes/Campo';
import { CardEsqueleto, CardEvento } from '../componentes/CardEvento';
import { Confirmacao } from '../componentes/Confirmacao';
import { Etiqueta } from '../componentes/Etiqueta';
import { useToast } from '../componentes/Toast';
import estilo from './Referencia.module.css';

const CORES = ['tinta', 'tinta-suave', 'papel', 'fundo', 'linha', 'borda-campo', 'laranja', 'laranja-claro', 'areia',
  'azul', 'sucesso', 'sucesso-fundo', 'erro', 'erro-fundo', 'neutro-fundo'];
const LETRAS = [48, 32, 24, 18, 16, 14];
const ESPACOS = [4, 8, 12, 16, 24, 32, 48, 64];

/** Todos os componentes em um só lugar. Só existe em desenvolvimento: veja App.tsx. */
export default function Referencia() {
  const [confirmando, setConfirmando] = useState(false);
  const avisar = useToast();
  return (
    <main className={estilo.pagina}>
      <title>Design system · Agenda Cultural</title>
      <h1>Design system</h1>

      <section>
        <h2>Cores</h2>
        <ul className={estilo.cores}>
          {CORES.map((c) => <li key={c}><i style={{ background: `var(--${c})` }} />--{c}</li>)}
        </ul>
      </section>

      <section>
        <h2>Letras</h2>
        {LETRAS.map((n) => (
          <p key={n} style={{ font: n >= 24 ? `800 var(--letra-${n}) / 1.1 var(--titulo)` : `var(--letra-${n}) / 1.5 var(--texto)` }}>
            {n} px, forró no quintal
          </p>
        ))}
      </section>

      <section>
        <h2>Espaços</h2>
        {ESPACOS.map((n) => <p key={n} className={estilo.espaco}><i style={{ width: `var(--espaco-${n})` }} />{n} px</p>)}
      </section>

      <section>
        <h2>Botões</h2>
        <div className={estilo.linha}>
          <Botao>Publicar</Botao>
          <Botao variante="secundario">Voltar</Botao>
          <Botao variante="perigo">Excluir</Botao>
          <Botao variante="texto">Limpar filtros</Botao>
          <Botao ocupado>Publicando</Botao>
          <BotaoLink to="/eventos">Ver agenda</BotaoLink>
        </div>
      </section>

      <section>
        <h2>Campos</h2>
        <div className={estilo.campos}>
          <Campo rotulo="Nome do local">{(c) => <input {...c} defaultValue="Quintal da Sanfona" />}</Campo>
          <Campo rotulo="Instagram" dica="Com ou sem o @">{(c) => <input {...c} placeholder="@seulocal" />}</Campo>
          <Campo rotulo="Bairro">{(c) => <select {...c}><option>Jatiúca</option><option>Centro</option></select>}</Campo>
          <Campo rotulo="E-mail" erro="Informe um e-mail válido">{(c) => <input {...c} type="email" defaultValue="ana@" />}</Campo>
          <Campo rotulo="Descrição">{(c) => <textarea {...c} rows={3} />}</Campo>
        </div>
      </section>

      <section>
        <h2>Avisos e etiquetas</h2>
        <Aviso>Este evento já aconteceu.</Aviso>
        <Aviso tom="sucesso">Conta criada. Faça login para continuar.</Aviso>
        <Aviso tom="erro">Não foi possível carregar os eventos. <Botao variante="texto">Tentar de novo</Botao></Aviso>
        <div className={estilo.linha}>
          <Etiqueta>Rascunho</Etiqueta><Etiqueta tom="sucesso">Publicado</Etiqueta><Etiqueta tom="erro">Cancelado</Etiqueta>
        </div>
      </section>

      <section>
        <h2>Confirmação e toast</h2>
        <div className={estilo.linha}>
          <Botao variante="perigo" onClick={() => setConfirmando(true)}>Cancelar evento</Botao>
          <Botao variante="secundario" onClick={() => avisar('Evento publicado')}>Mostrar toast</Botao>
        </div>
        <Confirmacao aberta={confirmando} titulo="Cancelar Forró no Quintal?" acao="Cancelar evento"
          consequencia="O evento continua na agenda, marcado como cancelado. Não dá para desfazer."
          aoFechar={() => setConfirmando(false)}
          aoConfirmar={() => { setConfirmando(false); avisar('Evento cancelado'); }} />
      </section>

      <section>
        <h2>Card de evento</h2>
        <Cards />
      </section>
    </main>
  );
}

/** Usa eventos de verdade: serve também para ver se a API está respondendo. */
function Cards() {
  const site = useQuery({ queryKey: ['site'], queryFn: ({ signal }) => api.site(signal) });
  const vitrine = useQuery({ queryKey: ['vitrine'], queryFn: ({ signal }) => api.vitrine(signal) });
  const erro = site.error ?? vitrine.error;
  if (erro) return <Aviso tom="erro">{erro.message}</Aviso>;
  const evento = vitrine.data?.destaques[0];
  if (vitrine.data && !evento) return <Aviso>A agenda está vazia.</Aviso>;

  const casos: EventoResumo[] = evento ? [
    evento,
    { ...evento, slug: 'sem-imagem', imagemCapaUrl: null },
    { ...evento, slug: 'cancelado', status: 'CANCELADO' },
  ] : [];
  return (
    <div className={estilo.cards}>
      {site.data && casos.map((e) => <CardEvento key={e.slug} evento={e} zona={site.data.zona} />)}
      <CardEsqueleto />
    </div>
  );
}
