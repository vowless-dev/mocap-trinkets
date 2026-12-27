# Mocap Plus - Trinkets

Makes items in [Trinkets](https://modrinth.com/mod/trinkets) slots show up in mocap recordings. Actors put them on and take them off like the recorded player, but the items have no effects.

**How to use it**
1. Install [Mocap Plus](https://modrinth.com/mod/mocap-plus), Trinkets and this addon
2. Record with `/mocap record <name>` and stop with `/mocap stop`
3. Play it with `/mocap play <name>`

Only the server needs this addon. Recordings from before you installed it need to be redone.

## Building

Put the Mocap Plus and Trinkets jars in `libs/fabric`, the libraries from inside of Trinkets in `libs/nested` and run `gradlew build`. `gradlew runClientGameTest` tests it in the game. Each Minecraft version is on its own branch.
