package com.sportsapp

import com.sportsapp.common.AppProperties
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.runApplication

@SpringBootApplication
@EnableConfigurationProperties(AppProperties::class)
class SportsAppApplication

fun main(args: Array<String>) {
    runApplication<SportsAppApplication>(*args)
}
