import { createContext, use, useCallback, useEffect, useState, type ReactNode } from 'react';
import estilo from './Toast.module.css';

const DURACAO = 5000;

interface Mensagem {
  id: number;
  texto: string;
}

const Contexto = createContext<(texto: string) => void>(() => {});

/** Confirma algo que deu certo: avisar('Evento publicado'). Erros usam Aviso, que não some sozinho. */
export const useToast = () => use(Contexto);

export function ToastProvider({ children }: { children: ReactNode }) {
  const [mensagem, setMensagem] = useState<Mensagem | null>(null);
  const avisar = useCallback((texto: string) => setMensagem((m) => ({ id: (m?.id ?? 0) + 1, texto })), []);

  useEffect(() => {
    if (!mensagem) return;
    const prazo = setTimeout(() => setMensagem(null), DURACAO);
    return () => clearTimeout(prazo);
  }, [mensagem]);

  return (
    <Contexto value={avisar}>
      {children}
      {/* Fica sempre na página: o leitor de tela só anuncia mudanças em uma região que já existia. */}
      <div role="status" className={estilo.regiao}>
        {mensagem && <p key={mensagem.id} className={estilo.toast}>{mensagem.texto}</p>}
      </div>
    </Contexto>
  );
}
