import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useNavigate, useParams } from 'react-router';
import { api, ErroApi } from '../../api/cliente';
import { consultas } from '../../api/consultas';
import type { LocalForm } from '../../api/tipos';
import { BotaoLink } from '../../componentes/Botao';
import { Campo } from '../../componentes/Campo';
import { Falha } from '../../componentes/Falha';
import { Formulario, numeroOpcional } from '../../componentes/Formulario';
import { useToast } from '../../componentes/Toast';
import { NaoEncontrada } from '../NaoEncontrada';
import estilo from './Organizador.module.css';

/** Cadastro e edição: sem id no endereço, é um local novo. */
export function EditarLocal() {
  const { id } = useParams();
  const cache = useQueryClient();
  const navegar = useNavigate();
  const avisar = useToast();
  const bairros = useQuery(consultas.bairros);
  const atual = useQuery({ ...consultas.localParaEditar(id ?? ''), enabled: id !== undefined });
  const titulo = id ? 'Editar local' : 'Novo local';

  if (atual.error instanceof ErroApi && atual.error.status === 404) return <NaoEncontrada />;
  const falhou = [atual, bairros].find((q) => q.isError && !q.data);
  const pronto = bairros.data && (!id || atual.data);
  const local: Partial<LocalForm> = atual.data ?? {};

  async function salvar(valor: (campo: string) => string) {
    const dados: LocalForm = {
      nome: valor('nome'),
      endereco: valor('endereco'),
      // Sem escolha vai nulo, e a API responde "Escolha o bairro".
      bairroId: (Number(valor('bairroId')) || null) as number,
      latitude: numeroOpcional(valor, 'latitude'),
      longitude: numeroOpcional(valor, 'longitude'),
      telefone: valor('telefone'),
      instagram: valor('instagram'),
      site: valor('site'),
      descricao: valor('descricao'),
    };
    await (id ? api.salvarLocal(id, dados) : api.criarLocal(dados));
    avisar(id ? 'Local atualizado' : 'Local cadastrado');
    void cache.invalidateQueries();
    await navegar('/organizador/locais');
  }

  return (
    <main>
      <title>{`${titulo} · Agenda Cultural`}</title>
      <div className={estilo.formulario}>
        <h1>{titulo}</h1>
        {falhou?.error && <Falha erro={falhou.error} aoTentar={falhou.refetch} />}
        {!pronto && !falhou && <div aria-busy="true" className={estilo.esqueleto} />}
        {pronto && (
          <Formulario botao="Salvar" aoEnviar={salvar}
            extra={<BotaoLink variante="texto" to="/organizador/locais">Voltar sem salvar</BotaoLink>}>
            {(erros) => (
              <>
                <Campo rotulo="Nome" erro={erros.nome}>
                  {(campo) => <input {...campo} name="nome" defaultValue={local.nome} />}
                </Campo>
                <div className={estilo.par}>
                  <Campo rotulo="Endereço" erro={erros.endereco}>
                    {(campo) => <input {...campo} name="endereco" defaultValue={local.endereco} />}
                  </Campo>
                  <Campo rotulo="Bairro" erro={erros.bairroId}>
                    {(campo) => (
                      <select {...campo} name="bairroId" defaultValue={local.bairroId ?? ''}>
                        <option value="">Escolha</option>
                        {bairros.data.map((b) => <option key={b.id} value={b.id}>{b.nome}</option>)}
                      </select>
                    )}
                  </Campo>
                </div>
                <Campo rotulo="Descrição (opcional)" erro={erros.descricao}>
                  {(campo) => <textarea {...campo} name="descricao" rows={5} defaultValue={local.descricao ?? ''} />}
                </Campo>
                <div className={estilo.par}>
                  <Campo rotulo="Telefone (opcional)" erro={erros.telefone}>
                    {(campo) => <input {...campo} type="tel" name="telefone" defaultValue={local.telefone ?? ''} />}
                  </Campo>
                  <Campo rotulo="Instagram (opcional)" erro={erros.instagram}>
                    {(campo) => <input {...campo} name="instagram" placeholder="@seulocal" autoCapitalize="none" defaultValue={local.instagram ?? ''} />}
                  </Campo>
                </div>
                <Campo rotulo="Site (opcional)" erro={erros.site}>
                  {(campo) => <input {...campo} type="url" name="site" placeholder="https://" defaultValue={local.site ?? ''} />}
                </Campo>
                <div className={estilo.par}>
                  <Campo rotulo="Latitude (opcional)" erro={erros.latitude}>
                    {(campo) => <input {...campo} name="latitude" placeholder="-9.665833" defaultValue={local.latitude ?? ''} />}
                  </Campo>
                  <Campo rotulo="Longitude (opcional)" erro={erros.longitude}>
                    {(campo) => <input {...campo} name="longitude" placeholder="-35.735278" defaultValue={local.longitude ?? ''} />}
                  </Campo>
                </div>
              </>
            )}
          </Formulario>
        )}
      </div>
    </main>
  );
}
