import { test, expect } from '@plugwright/runner';
import { befriend } from './helpers.js';

test('/friend list shows an online friend', async ({ player, createPlayer }) => {
  const sam = await createPlayer();
  await befriend(player, sam);

  player.chat('/friend list');
  await expect(player).toHaveReceivedMessage('Your friends (1/1)');
  await expect(player).toHaveReceivedMessage(`${sam.username} - online for`);
});

test('an empty friends list says how to add one', async ({ player }) => {
  player.chat('/friend list');
  await expect(player).toHaveReceivedMessage('You have no friends yet. Add one with /friend add <player>.');
});

test('a favourite is marked and can be unmarked', async ({ player, createPlayer }) => {
  const sam = await createPlayer();
  await befriend(player, sam);

  player.chat(`/friend favourite ${sam.username}`);
  await expect(player).toHaveReceivedMessage(`You marked ${sam.username} as a favourite.`);
  player.chat('/friend list');
  await expect(player).toHaveReceivedMessage(`[❤] ${sam.username} - online for`);
  player.chat(`/friend favourite ${sam.username}`);
  await expect(player).toHaveReceivedMessage(`${sam.username} is no longer a favourite.`);
});

test('removing a friend tells both players', async ({ player, createPlayer }) => {
  const sam = await createPlayer();
  await befriend(player, sam);

  player.chat(`/friend remove ${sam.username}`);
  await expect(player).toHaveReceivedMessage(`${sam.username} is no longer your friend.`);
  await expect(sam).toHaveReceivedMessage(`${player.username} removed you from their friends.`);

  player.chat(`/friend remove ${sam.username}`);
  await expect(player).toHaveReceivedMessage(`${sam.username} is not your friend.`);
});

test('a friend leaving and coming back is announced', async ({ player, createPlayer }) => {
  const sam = await createPlayer();
  const samName = sam.username;
  await befriend(player, sam);

  sam.bot.quit();
  await expect(player).toHaveReceivedMessage(`${samName} is now offline.`);

  const samAgain = await createPlayer({ username: samName });
  await expect(player).toHaveReceivedMessage(`${samName} is now online.`);
  await expect(samAgain).toHaveReceivedMessage('1 friend is online.');
});

test('a joining player hears about open requests', async ({ player, createPlayer }) => {
  const sam = await createPlayer();
  const samName = sam.username;
  player.chat(`/friend add ${samName}`);
  await expect(sam).toHaveReceivedMessage('sent you a friend request');

  sam.bot.quit();
  const samAgain = await createPlayer({ username: samName });
  await expect(samAgain).toHaveReceivedMessage('You have 1 open friend request. /friend requests');
});
