import { definePlugin, Session } from '@plugwright/runner';

/**
 * Makes every bot connect as a 1.21.11 client, and warms the server up before the first test.
 *
 * The server runs Paper 26.3, which mineflayer cannot speak yet. ViaVersion and ViaBackwards on
 * the test server translate for older clients, so the bots join as 1.21.11 instead. Plugwright
 * hands the bots the server's minecraftVersion and has no setting for a separate client version,
 * so this wraps Session.createBot when the runner loads the plugin, before any bot connects.
 * Set PLUGWRIGHT_BOT_VERSION to try another client version.
 */
const BOT_VERSION = process.env.PLUGWRIGHT_BOT_VERSION ?? '1.21.11';
const WARM_UP_TIMEOUT_MS = 60_000;

const createBot = Session.prototype.createBot;
Session.prototype.createBot = function (options) {
    return createBot.call(this, { ...options, version: BOT_VERSION });
};

export default definePlugin({
    name: 'client-version',

    /**
     * The first join after start-up is slow (ViaVersion finishes loading its mappings, the JVM is
     * cold) and could outrun the first test's 5-second assertions. One bot joins and leaves here,
     * before any test, so every test starts against a warm server.
     */
    async setup({ session, env }) {
        const bot = session.createBot({ ...env.connection(), username: 'pw_warmup' });
        try {
            await new Promise<void>((resolve, reject) => {
                const timer = setTimeout(() => reject(new Error('The warm-up bot did not spawn in time')),
                    WARM_UP_TIMEOUT_MS);
                bot.once('spawn', () => {
                    clearTimeout(timer);
                    resolve();
                });
                bot.once('kicked', reason => {
                    clearTimeout(timer);
                    reject(new Error(`The warm-up bot was kicked: ${reason}`));
                });
            });
        } finally {
            bot.quit();
            session.removeBot(bot);
        }
    },
});
