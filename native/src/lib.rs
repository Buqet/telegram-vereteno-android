use jni::objects::{JClass, JString};
use jni::sys::{jint, jlong, jstring};
use jni::JNIEnv;
use std::sync::OnceLock;
use std::sync::Mutex;
use tokio::runtime::Runtime;
use vereteno::{Config, Handle};

static RUNTIME: OnceLock<Runtime> = OnceLock::new();
static HANDLE: Mutex<Option<Handle>> = Mutex::new(None);

fn runtime() -> &'static Runtime {
    RUNTIME.get_or_init(|| Runtime::new().expect("Tokio runtime"))
}

#[no_mangle]
pub extern "system" fn Java_com_buqet_vereteno_NativeBridge_nativeStart(
    mut env: JNIEnv,
    _class: JClass,
    port: jint,
    secret: JString,
) -> jstring {
    let secret = env.get_string(&secret).map(|s| s.to_string_lossy().into_owned()).ok().filter(|s| !s.is_empty());
    let config = Config { port: port as u16, secret, ..Config::default() };
    let result = runtime().block_on(vereteno::start(config)).map(|handle| {
        let links = handle.links().join("\n");
        *HANDLE.lock().unwrap() = Some(handle);
        links
    }).unwrap_or_else(|e| format!("ERROR: {e}"));
    env.new_string(result).map(|s| s.into_raw()).unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_com_buqet_vereteno_NativeBridge_nativeStop(_env: JNIEnv, _class: JClass) {
    // Отпускаем блокировку до ожидания, чтобы опрос статуса из UI не зависал.
    let handle = HANDLE.lock().unwrap().take();
    if let Some(handle) = handle { runtime().block_on(handle.stop()); }
}

#[no_mangle]
pub extern "system" fn Java_com_buqet_vereteno_NativeBridge_nativeNetworkChanged(_env: JNIEnv, _class: JClass) {
    if let Some(handle) = HANDLE.lock().unwrap().as_ref() { runtime().block_on(handle.network_changed()); }
}

#[no_mangle]
pub extern "system" fn Java_com_buqet_vereteno_NativeBridge_nativeStatus(_env: JNIEnv, _class: JClass) -> jint {
    if HANDLE.lock().unwrap().is_some() { 1 } else { 0 }
}

#[no_mangle]
pub extern "system" fn Java_com_buqet_vereteno_NativeBridge_nativeActiveConnections(_env: JNIEnv, _class: JClass) -> jlong {
    HANDLE.lock().unwrap().as_ref().map(|h| h.stats().connections_active as jlong).unwrap_or(0)
}

#[no_mangle]
pub extern "system" fn Java_com_buqet_vereteno_NativeBridge_nativeLinks(
    env: JNIEnv,
    _class: JClass,
) -> jstring {
    let links = HANDLE
        .lock()
        .unwrap()
        .as_ref()
        .map(|handle| handle.links().join("\n"))
        .unwrap_or_default();
    env.new_string(links).map(|s| s.into_raw()).unwrap_or(std::ptr::null_mut())
}
