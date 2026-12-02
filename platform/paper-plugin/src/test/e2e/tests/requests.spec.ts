import { test, expect } from '@plugwright/runner';
import { sendRequest } from './helpers.js';

// Wording comes from the shipped messages.yml, as plain text. "Friends »" is its prefix.

test('a request is sent, accepted, and both players are told', async ({ player, createPlayer }) => {
  const sam = await createPlayer();

  player.chat(`/friend add ${sam.username}`);
  await expect(player).toHaveReceivedMessage(`You sent a friend request to ${sam.username}.`);
  await expect(sam).toHaveReceivedMessage(`${player.username} sent you a friend request. [Accept] [Deny]`);

  sam.chat(`/friend accept ${player.username}`);
  await expect(sam).toHaveReceivedMessage(`${player.username} is now your friend.`);
  await expect(player).toHaveReceivedMessage(`${sam.username} accepted your friend request.`);
});

test('a request is denied and the sender is told', async ({ player, createPlayer }) => {
  const sam = await createPlayer();
  await sendRequest(player, sam);

  sam.chat(`/friend deny ${player.username}`);
  await expect(sam).toHaveReceivedMessage(`You denied ${player.username}'s friend request.`);
  await expect(player).toHaveReceivedMessage(`${sam.username} denied your friend request.`);
});

test('a second request to the same player is refused', async ({ player, createPlayer }) => {
  const sam = await createPlayer();
  player.chat(`/friend add ${sam.username}`);
  await expect(player).toHaveReceivedMessage('You sent a friend request');

  player.chat(`/friend add ${sam.username}`);
  await expect(player).toHaveReceivedMessage(`You already sent ${sam.username} a friend request.`);
});

test('adding someone who already sent you a request asks you to accept it', async ({ player, createPlayer }) => {
  const sam = await createPlayer();
  await sendRequest(sam, player);

  player.chat(`/friend add ${sam.username}`);
  await expect(player).toHaveReceivedMessage(`${sam.username} already sent you a friend request. [Accept] [Deny]`);
});

test('a player who blocks requests cannot be sent one', async ({ player, createPlayer }) => {
  const sam = await createPlayer();
  sam.chat('/friend toggleinvites');
  await expect(sam).toHaveReceivedMessage('Friend requests are now blocked.');

  player.chat(`/friend add ${sam.username}`);
  await expect(player).toHaveReceivedMessage(`${sam.username} does not accept friend requests.`);
});

test('a name that has never joined is reported', async ({ player }) => {
  player.chat('/friend add NeverJoined123');
  await expect(player).toHaveReceivedMessage('NeverJoined123 has never been online.');
});

test('a player cannot befriend themselves', async ({ player }) => {
  player.chat(`/friend add ${player.username}`);
  await expect(player).toHaveReceivedMessage('You cannot do that to yourself.');
});

test('accepting without a request is refused', async ({ player, createPlayer }) => {
  const sam = await createPlayer();
  player.chat(`/friend accept ${sam.username}`);
  await expect(player).toHaveReceivedMessage(`You have no friend request from ${sam.username}.`);
});

test('/friend requests lists open requests with buttons', async ({ player, createPlayer }) => {
  const sam = await createPlayer();
  await sendRequest(sam, player);

  player.chat('/friend requests');
  await expect(player).toHaveReceivedMessage('Open requests (1/1)');
  await expect(player).toHaveReceivedMessage(`- ${sam.username} [Accept] [Deny]`);
});
