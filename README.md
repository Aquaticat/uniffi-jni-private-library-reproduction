# UniFFI Kotlin JNI loads a library by name after a successful absolute load

This reproduces the library loading limitation in `uniffi-bindgen-kotlin-jni` 0.33.0
for the proposed `bindings.kotlin.loader_function` setting in `mozilla/uniffi-rs`.
A test sandbox can give each class loader a private copy of the same native library.
This example isolates one such copy in a plain JVM process.
It needs neither an Android SDK nor Robolectric.

## Reproduce on Linux

Use stable Rust,
a JDK with native access support and Kotlin 2.5.0 on `PATH`.
The [workflow](.github/workflows/reproduce.yml) verifies the compiler download.
Cargo checks the release dependencies against [Cargo.lock](Cargo.lock).

Build the library and generated Kotlin.
The control should print `hello from Rust`.

```sh
# From the repository root
cargo build --locked --package greeting_native
cargo run --locked --package generator -- bindings src:greeting_native target/generated
kotlinc target/generated Main.kt -include-runtime -d target/demo.jar
java --enable-native-access=ALL-UNNAMED -Djava.library.path=target/debug -jar target/demo.jar
```

Use the **same JAR** and an identical copy of the library outside the search path.

```sh
# From the repository root
mkdir -p target/empty
cp target/debug/libgreeting_native.so target/private.so
java --enable-native-access=ALL-UNNAMED -Djava.library.path=target/empty -Dprivate.copy=target/private.so -jar target/demo.jar
```

`System.load succeeded` appears first.
Then `uniffi.Scaffolding` calls `System.loadLibrary("greeting_native")` and the JVM throws
`java.lang.UnsatisfiedLinkError: no greeting_native in java.library.path: target/empty`.
The last workflow step fails on that call.
A setup failure does not reproduce the problem.

## Check the proposed change

In a disposable checkout after building the release example,
run the commands here once.
They change the configuration and regenerate the Kotlin bindings with the proposed generator.
They leave the private library and the original JAR in place.

```sh
# From the repository root
echo 'loader_function = "demo.loadPrivateCopy"' >> api/uniffi.toml
cargo --config 'patch.crates-io.uniffi-bindgen-kotlin-jni.git="https://github.com/Aquaticat/uniffi-rs"' \
      --config 'patch.crates-io.uniffi-bindgen-kotlin-jni.rev="5e58bb004d0b8bf822142bc5d42d85568d8e268d"' \
      run --package generator -- bindings src:greeting_native target/patched
kotlinc target/patched Main.kt -include-runtime -d target/patched.jar
java --enable-native-access=ALL-UNNAMED -Djava.library.path=target/empty -Dprivate.copy=target/private.so -jar target/patched.jar
```

The application and the generated initializer both call `demo.loadPrivateCopy()`.
The same JVM loads the same absolute path twice and prints `hello from Rust`.
There are no edits to generated Kotlin.
