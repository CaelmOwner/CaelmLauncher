use jni::objects::{JClass, JString};
use jni::sys::jstring;
use jni::JNIEnv;
use std::fs;
use std::path::Path;

#[no_mangle]
pub extern "system" fn Java_com_caelm_launcher_MainActivity_prepareGame263(
    mut env: JNIEnv,
    _class: JClass,
    instance_dir: JString,
) -> jstring {
    let dir_str: String = env
        .get_string(&instance_dir)
        .map(|s| s.into())
        .unwrap_or_default();

    let path = Path::new(&dir_str);
    if !path.exists() {
        let _ = fs::create_dir_all(path);
    }

    let mut found_files: Vec<String> = Vec::new();
    if let Ok(entries) = fs::read_dir(path) {
        for entry in entries.flatten() {
            let name = entry.file_name().to_string_lossy().into_owned();
            if name.ends_with(".so") || name.ends_with(".apk") || name.ends_with(".bin") || name.contains("26.3") {
                found_files.push(name);
            }
        }
    }

    let result = if found_files.is_empty() {
        format!(
            "FOLDER SIAP: {}\nBelum ada file runtime/game 26.3 (.so/.apk/.bin) di dalamnya.",
            dir_str
        )
    } else {
        format!(
            "DITEMUKAN {} FILE DI 26.3: {}\nSiap lanjut ke tahap eksekusi runtime.",
            found_files.len(),
            found_files.join(", ")
        )
    };

    env.new_string(result)
        .expect("Gagal membuat string JNI")
        .into_raw()
}
