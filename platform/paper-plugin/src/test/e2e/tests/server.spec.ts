import { test, expect } from '@plugwright/runner';

test('the console is told that /friend is for players', { requires: { console: true } }, async ({ server }) => {
  const reply = await server.execute('friend add Someone');
  expect(reply).toContain('Only players can use this.');
});

test('a player who is not staff cannot reload', async ({ player }) => {
  player.chat('/friend reload');
  await expect(player).not.toHaveReceivedMessage('Reloaded config.yml and messages.yml.');
});
