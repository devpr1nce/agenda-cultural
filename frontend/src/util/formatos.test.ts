import { expect, test } from 'vitest';
import { ZONA } from '../teste/evento';
import { dataCompleta, dataSimples, dia, diaDaSemana, horario, mes, preco } from './formatos';

test('usa o dia do fuso do site, e não o de UTC', () => {
  const inicio = '2026-12-27T01:00:00Z'; // ainda é sábado à noite no Brasil
  expect([diaDaSemana(inicio, ZONA), dia(inicio, ZONA), mes(inicio, ZONA)]).toEqual(['sáb', '26', 'dez']);
});

test('evento que vira a noite mostra o horário', () => {
  expect(horario('2026-12-27T01:00:00Z', '2026-12-27T07:00:00Z', ZONA)).toBe('22:00 às 04:00');
});

test('evento de vários dias mostra até quando', () => {
  expect(horario('2026-12-27T13:00:00Z', '2027-01-17T13:00:00Z', ZONA)).toBe('em cartaz até 17/01');
});

test('meia-noite é 00:00, e não 24:00', () => {
  expect(horario('2026-12-27T00:00:00Z', '2026-12-27T03:00:00Z', ZONA)).toBe('21:00 às 00:00');
});

test('preço', () => {
  expect(preco({ gratuito: true, precoMinimo: null })).toBe('Gratuito');
  expect(preco({ gratuito: false, precoMinimo: 1234.5 })).toBe('A partir de R$\u00a01.234,50');
});

// Mesmo caso de FormatadorDatasTest.java: as telas do organizador ainda usam o formato do servidor.
test('data completa e data sem horário', () => {
  expect(dataCompleta('2026-12-27T01:00:00Z', ZONA)).toBe('sáb., 26/12/2026 às 22:00');
  expect(dataSimples('2027-12-31')).toBe('31/12/2027');
});
