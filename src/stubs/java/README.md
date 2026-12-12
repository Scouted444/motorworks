Compile-only stand-ins for the classes Motorworks calls in two optional mods (Devices Mod 0.8.4 and MineDevice 2.0.x).
They let the compatibility code build without those mods; build.gradle leaves them out of the jar, so in game the real
mods' classes are used. Only the members Motorworks touches are declared, with the real signatures.
