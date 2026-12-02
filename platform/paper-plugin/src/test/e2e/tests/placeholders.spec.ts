import { test, expect } from '@plugwright/runner';
import { befriend, sendRequest } from './helpers.js';

// /papi parse replies with the parsed text alone, so each value is matched as the whole message.
const exactly = (text: string) => new RegExp(`^${text.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}$`);

test('%friends_*% counts friends, online friends and open requests', async ({ player, createPlayer }) => {
  const sam = await createPlayer();
  const kim = await createPlayer();
  await befriend(player, sam);
  await sendRequest(kim, player);
  await player.makeOp();

  player.chat('/papi parse me %friends_friendstotal%');
  await expect(player).toHaveReceivedMessage(exactly('1'));
  player.chat('/papi parse me %friends_friendsonline% online');
  await expect(player).toHaveReceivedMessage(exactly('1 online'));
  player.chat('/papi parse me %friends_openrequests% open');
  await expect(player).toHaveReceivedMessage(exactly('1 open'));
});

test('%friends_status% shows the status, or the no-status text', async ({ player }) => {
  await player.makeOp();
  player.chat('/papi parse me %friends_status%');
  await expect(player).toHaveReceivedMessage(exactly('No status'));

  player.chat('/friend status afk');
  await expect(player).toHaveReceivedMessage('Your status is now afk.');
  player.chat('/papi parse me [%friends_status%]');
  await expect(player).toHaveReceivedMessage(exactly('[afk]'));
});

test('the setting placeholders follow the toggles', async ({ player }) => {
  await player.makeOp();
  player.chat('/papi parse me %friends_invites%');
  await expect(player).toHaveReceivedMessage(exactly('true'));

  player.chat('/friend toggleinvites');
  await expect(player).toHaveReceivedMessage('Friend requests are now blocked.');
  player.chat('/papi parse me invites=%friends_invites%');
  await expect(player).toHaveReceivedMessage(exactly('invites=false'));
});

test('an unknown %friends_*% parameter is left as typed', async ({ player }) => {
  await player.makeOp();
  player.chat('/papi parse me %friends_nonsense%');
  await expect(player).toHaveReceivedMessage(exactly('%friends_nonsense%'));
});
