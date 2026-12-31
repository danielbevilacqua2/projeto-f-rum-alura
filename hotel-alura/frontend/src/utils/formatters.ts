import { FormaPagamento } from '../types';

const brlFormatter = new Intl.NumberFormat('pt-BR', {
  style: 'currency',
  currency: 'BRL',
});

export function formatarBRL(valor: number): string {
  return brlFormatter.format(valor);
}

export function formatarDataBR(isoDate: string): string {
  if (!isoDate) return '';
  const [ano, mes, dia] = isoDate.split('-');
  if (!ano || !mes || !dia) return isoDate;
  return `${dia}/${mes}/${ano}`;
}

export function aplicarMascaraTelefone(valor: string): string {
  const digitos = valor.replace(/\D/g, '').slice(0, 11);
  if (digitos.length <= 2) return digitos;
  if (digitos.length <= 6) return `(${digitos.slice(0, 2)}) ${digitos.slice(2)}`;
  if (digitos.length <= 10) {
    return `(${digitos.slice(0, 2)}) ${digitos.slice(2, 6)}-${digitos.slice(6)}`;
  }
  return `(${digitos.slice(0, 2)}) ${digitos.slice(2, 7)}-${digitos.slice(7)}`;
}

export function calcularPreviaDiarias(
  dataEntrada: string,
  dataSaida: string,
  valorDiaria: number
): { dias: number; total: number } | null {
  if (!dataEntrada || !dataSaida || !Number.isFinite(valorDiaria) || valorDiaria <= 0) {
    return null;
  }
  const inicio = new Date(`${dataEntrada}T00:00:00`);
  const fim = new Date(`${dataSaida}T00:00:00`);
  const diffMs = fim.getTime() - inicio.getTime();
  const dias = Math.round(diffMs / (1000 * 60 * 60 * 24));
  if (dias <= 0) return null;
  const total = Math.round(dias * valorDiaria * 100) / 100;
  return { dias, total };
}

export const FORMAS_PAGAMENTO_LABEL: Record<FormaPagamento, string> = {
  CARTAO_CREDITO: 'Cartão de Crédito',
  CARTAO_DEBITO: 'Cartão de Débito',
  PIX: 'PIX',
  DINHEIRO: 'Dinheiro',
  BOLETO: 'Boleto',
};
