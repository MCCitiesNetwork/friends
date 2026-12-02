import { test, expect } from '@plugwright/runner';

test('a status is set and removed', async ({ player }) => {
  player.chat('/friend status building a castle');
  await expect(player).toHaveReceivedMessage('Your status is now building a castle.');
  player.chat('/friend removestatus');
  await expect(player).toHaveReceivedMessage('Your status has been removed.');
});

test('a status longer than 64 characters is refused', async ({ player }) => {
  player.chat(`/friend status ${'x'.repeat(65)}`);
  await expect(player).toHaveReceivedMessage('Your status is too long. At most 64 characters.');
});

test('a status is shown as typed, never as formatting', async ({ player }) => {
  player.chat('/friend status <red>hi');
  await expect(player).toHaveReceivedMessage('Your status is now <red>hi.');
});

test('each toggle flips its setting and says so', async ({ player }) => {
  player.chat('/friend togglenotifies');
  await expect(player).toHaveReceivedMessage('Join and leave messages are now off.');
  player.chat('/friend togglenotifies');
  await expect(player).toHaveReceivedMessage('Join and leave messages are now on.');
  player.chat('/friend togglelastseen');
  await expect(player).toHaveReceivedMessage('Your friends can no longer see when you were last online.');
  player.chat('/friend toggleinvites');
  await expect(player).toHaveReceivedMessage('Friend requests are now blocked.');
});

test('staff can clear another player\'s status, who is told', async ({ player, createPlayer }) => {
  const sam = await createPlayer();
  sam.chat('/friend status afk');
  await expect(sam).toHaveReceivedMessage('Your status is now afk.');

  await player.makeOp();
  player.chat(`/friend removestatus ${sam.username}`);
  await expect(player).toHaveReceivedMessage(`You removed ${sam.username}'s status.`);
  await expect(sam).toHaveReceivedMessage('A staff member removed your status.');
});

test('staff can reload the config and messages', async ({ player }) => {
  await player.makeOp();
  player.chat('/friend reload');
  await expect(player).toHaveReceivedMessage('Reloaded config.yml and messages.yml.');
});
