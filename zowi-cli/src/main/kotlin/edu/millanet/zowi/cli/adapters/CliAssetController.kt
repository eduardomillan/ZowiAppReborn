package edu.millanet.zowi.cli.adapters

import edu.millanet.zowi.api.AssetController
import edu.millanet.zowi.api.AssetProvider
import java.io.IOException
import java.io.InputStream

class CliAssetController(private val assetProvider: AssetProvider) : AssetController {

    @Throws(IOException::class)
    override fun openAsset(path: String): InputStream {
        return assetProvider.openAsset(path)
    }
}
