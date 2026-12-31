export type Role = 'GERENTE' | 'FUNCIONARIO';

export type FormaPagamento =
  | 'CARTAO_CREDITO'
  | 'CARTAO_DEBITO'
  | 'PIX'
  | 'DINHEIRO'
  | 'BOLETO';

export interface UsuarioResumo {
  id: number;
  nome: string;
  email: string;
  role: Role;
}

export interface AuthResponse {
  token: string;
  tipo: string;
  expiraEm: string;
  usuario: UsuarioResumo;
}

export interface UsuarioResponse {
  id: number;
  nome: string;
  email: string;
  role: Role;
  ativo: boolean;
  dataCriacao: string;
}

export interface CriarUsuarioRequest {
  nome: string;
  email: string;
  senha: string;
  role: Role;
}

export interface HospedeRequest {
  nome: string;
  sobrenome: string;
  dataNascimento: string;
  nacionalidade: string;
  telefone: string;
}

export interface HospedeResponse {
  id: number;
  nome: string;
  sobrenome: string;
  nomeCompleto: string;
  dataNascimento: string;
  nacionalidade: string;
  telefone: string;
  usuarioId: number;
  usuarioNome: string;
  totalReservas: number;
  dataCriacao: string;
}

export interface ReservaRequest {
  hospedeId: number;
  dataEntrada: string;
  dataSaida: string;
  valorDiaria: number;
  formaPagamento: FormaPagamento;
}

export interface ReservaResponse {
  id: number;
  numeroReserva: string;
  hospedeId: number;
  hospedeNomeCompleto: string;
  hospedeSobrenome: string;
  dataEntrada: string;
  dataSaida: string;
  quantidadeDiarias: number;
  valorDiaria: number;
  valorTotal: number;
  formaPagamento: FormaPagamento;
  usuarioId: number;
  usuarioNome: string;
  dataCriacao: string;
}

export interface ProblemDetail {
  title?: string;
  status?: number;
  detail?: string;
  instance?: string;
  errors?: Record<string, string>;
}
