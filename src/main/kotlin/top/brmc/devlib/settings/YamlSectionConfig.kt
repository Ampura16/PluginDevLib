package top.brmc.devlib.settings

class YamlSectionConfig(pathPrefix: String) : YamlConfig() {
    init {
        this.setPathPrefix(pathPrefix)
    }
}
