import { describe, expect, it } from 'vitest';
import {
  aplicarMascaraTelefone,
  calcularPreviaDiarias,
  formatarBRL,
  formatarDataBR,
} from './formatters';

describe('formatters', () => {
  it('formata valores numericos em BRL corretamente', () => {
    expect(formatarBRL(750)).toContain('750,00');
    expect(formatarBRL(250.5)).toContain('250,50');
  });

  it('formata data ISO para dd/mm/yyyy', () => {
    expect(formatarDataBR('2026-05-10')).toBe('10/05/2026');
  });

  it('aplica mascara de telefone celular brasileiro', () => {
    expect(aplicarMascaraTelefone('11987654321')).toBe('(11) 98765-4321');
    expect(aplicarMascaraTelefone('1133334444')).toBe('(11) 3333-4444');
  });

  it('calcula previa de 3 diarias de 10/05 a 13/05 com diaria R$ 250,00 = 750.00', () => {
    const res = calcularPreviaDiarias('2026-05-10', '2026-05-13', 250);
    expect(res).toEqual({ dias: 3, total: 750 });
  });

  it('retorna null para dataSaida igual ou anterior a dataEntrada ou diaria <= 0 (RI-004)', () => {
    expect(calcularPreviaDiarias('2026-05-10', '2026-05-10', 250)).toBeNull();
    expect(calcularPreviaDiarias('2026-05-13', '2026-05-10', 250)).toBeNull();
    expect(calcularPreviaDiarias('2026-05-10', '2026-05-13', 0)).toBeNull();
    expect(calcularPreviaDiarias('2026-05-10', '2026-05-13', -100)).toBeNull();
  });
});
