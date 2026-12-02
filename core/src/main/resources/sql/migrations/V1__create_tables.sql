CREATE TABLE IF NOT EXISTS FriendsPlayer (
    playerUuid UUID NOT NULL,
    allowRequests BOOLEAN NOT NULL,
    notifyOnJoin BOOLEAN NOT NULL,
    showLastSeen BOOLEAN NOT NULL,
    lastSeen DATETIME NOT NULL,
    status VARCHAR(64) NULL,
    PRIMARY KEY (playerUuid)
);

CREATE TABLE IF NOT EXISTS Friendship (
    playerUuid UUID NOT NULL,
    friendUuid UUID NOT NULL,
    favourite BOOLEAN NOT NULL,
    createdTime DATETIME NOT NULL,
    PRIMARY KEY (playerUuid, friendUuid),
    FOREIGN KEY (playerUuid) REFERENCES FriendsPlayer (playerUuid) ON DELETE CASCADE,
    FOREIGN KEY (friendUuid) REFERENCES FriendsPlayer (playerUuid) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS FriendRequest (
    senderUuid UUID NOT NULL,
    targetUuid UUID NOT NULL,
    createdTime DATETIME NOT NULL,
    PRIMARY KEY (senderUuid, targetUuid),
    FOREIGN KEY (senderUuid) REFERENCES FriendsPlayer (playerUuid) ON DELETE CASCADE,
    FOREIGN KEY (targetUuid) REFERENCES FriendsPlayer (playerUuid) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_friend_request_target ON FriendRequest (targetUuid);
