uniffi::setup_scaffolding!();

#[uniffi::export]
pub fn greet() -> String {
    String::from("hello from Rust")
}
