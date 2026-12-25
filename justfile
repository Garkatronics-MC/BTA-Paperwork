# Recipes to build, test and launch Paperwork in a dev client/server.
# Commands run inside the Nix dev shell from flake.nix.
# Run `just --list` to see them.

# Default: launch the game client
default: client

# Launch the Minecraft client with the mod loaded
client:
    nix develop --command ./gradlew runClient

# Launch the Minecraft client headless (Xvfb + software GL) from .#headless
headless:
    nix develop .#headless --command ./gradlew runClient

# Launch the Minecraft server with the mod loaded
server:
    nix develop --command ./gradlew runServer

# Compile, process resources and run tests
build:
    nix develop --command ./gradlew build

# Run the JUnit tests only
test:
    nix develop --command ./gradlew test

# Source hygiene and the JUnit tests (what CI and the pre-commit hook run)
check:
    nix develop --command ./gradlew check

# Point git at the tracked pre-commit hook
hooks:
    git config core.hooksPath .githooks

# Delete build outputs
clean:
    nix develop --command ./gradlew clean
