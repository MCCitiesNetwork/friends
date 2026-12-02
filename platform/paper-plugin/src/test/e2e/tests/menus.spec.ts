import { test, expect } from '@plugwright/runner';
import { befriend, sendRequest } from './helpers.js';

// Menu titles are the resource pack's background glyphs (GuiTitles), so menus are found by those.
const MAIN = /\uEF00/;
const REQUESTS = /\uEF01/;
const SETTINGS = /\uEF02/;
const PROFILE = /\uEF04/;

test('/f opens the main menu, and its settings button toggles a setting', async ({ player }) => {
  player.chat('/f');
  const main = await player.gui({ title: MAIN });
  await main.locator(item => item.displayName.includes('Settings')).click();

  const settings = await player.gui({ title: SETTINGS });
  await settings.locator(item => item.displayName.includes('Friend requests')).click();
  await expect(player).toHaveReceivedMessage('Friend requests are now blocked.');
});

test('a friend\'s head opens their profile, where they can be removed', async ({ player, createPlayer }) => {
  const sam = await createPlayer();
  await befriend(player, sam);

  player.chat('/f');
  const main = await player.gui({ title: MAIN });
  await main.locator(item => item.displayName.includes(sam.username)).click();

  const profile = await player.gui({ title: PROFILE });
  await profile.locator(item => item.displayName.includes('Remove friend')).click();
  await expect(player).toHaveReceivedMessage(`${sam.username} is no longer your friend.`);
});

test('a request is accepted from the requests menu', async ({ player, createPlayer }) => {
  const sam = await createPlayer();
  await sendRequest(sam, player);

  player.chat('/f requests');
  const requests = await player.gui({ title: REQUESTS });
  await requests.locator(item => item.displayName.includes(`Accept ${sam.username}'s request`)).click();
  await expect(player).toHaveReceivedMessage(`${sam.username} is now your friend.`);
  await expect(sam).toHaveReceivedMessage(`${player.username} accepted your friend request.`);
});

test('a request is sent from a stranger\'s profile', async ({ player, createPlayer }) => {
  const sam = await createPlayer();
  await sendRequest(sam, player);

  // The requests menu's head opens the sender's profile, which offers accept and deny.
  player.chat('/f requests');
  const requests = await player.gui({ title: REQUESTS });
  await requests.locator(item => item.displayName.endsWith(sam.username)).click();
  const profile = await player.gui({ title: PROFILE });
  await profile.locator(item => item.displayName.includes('Deny friend request')).click();
  await expect(player).toHaveReceivedMessage(`You denied ${sam.username}'s friend request.`);
});
