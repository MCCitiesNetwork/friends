import { expect } from '@plugwright/runner';
import type { PlayerWrapper } from '@plugwright/runner';

/** `from` sends `to` a friend request, and `to` is seen to receive it. */
export async function sendRequest(from: PlayerWrapper, to: PlayerWrapper): Promise<void> {
  from.chat(`/friend add ${to.username}`);
  await expect(to).toHaveReceivedMessage('sent you a friend request');
}

/** Makes the two players friends through the commands, as a player would. */
export async function befriend(a: PlayerWrapper, b: PlayerWrapper): Promise<void> {
  await sendRequest(a, b);
  b.chat(`/friend accept ${a.username}`);
  await expect(a).toHaveReceivedMessage('accepted your friend request');
}
