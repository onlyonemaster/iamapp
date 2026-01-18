package mms5.onepagebook.com.onlyonesms.db

import java.io.Serializable

public class CallListConfigurationVo  : Serializable {


    var seq: Int = 0
    var number: String = ""
    var name: String = ""

    constructor() {}
    constructor(
        seq: Int,
        number: String,
        name: String
    ) {
        this.seq = seq
        this.number = number
        this.name = name
    }

    constructor(
        number: String,
        name: String
    ) {
        this.number = number
        this.name = name
    }


    companion object {

        private const val serialVersionUID = 1L
    }
}
